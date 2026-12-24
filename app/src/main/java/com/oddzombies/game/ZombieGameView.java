package com.oddzombies.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/**
 * ODD ZOMBIES: LAST SHIFT
 * A portrait-independent, landscape arcade survival game rendered with Android Canvas.
 */
public class ZombieGameView extends View {
    private static final int W=960,H=540;
    private static final int WORLD_W=1800,WORLD_H=1200;
    private static final int BG=0xff080e13, PANEL=0xff111d23, PANEL2=0xff1a2b30;
    private static final int ACID=0xffc7e36b, GOLD=0xffffbd69, TEXT=0xffe9efdf;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap playerSprite, playerHoldSprite, enemySprite, floorTile;
    private Bitmap scoutWalk, tankWalk, medicWalk, drifterWalk, runnerWalk, bruteWalk, propAtlas;
    private float cameraX,cameraY;
    private int playerFacing=3,weapon=0;
    private final Random rng=new Random();
    private final ArrayList<Enemy> enemies=new ArrayList<>();
    private final ArrayList<Bullet> bullets=new ArrayList<>();
    private final ArrayList<Particle> particles=new ArrayList<>();
    private final ArrayList<Pickup> pickups=new ArrayList<>();
    private final ToneGenerator tones;
    private final LocalMultiplayer multiplayer;
    private final SharedPreferences prefs;

    private static final String[] HERO={"SCOUT","TANK","MEDIC"};
    private static final String[] HERO_DESC={"QUICK HANDS","HEAVY HITTER","FIELD SUPPORT"};
    private static final int[] HERO_COLOR={0xffe7b66f,0xffcf7966,0xff80c7ad};
    private static final String[] WEAPONS={"CARBINE","SHOTGUN","SMG","HEAVY"};
    private int selectedHero;
    private float px=WORLD_W/2f,py=WORLD_H/2f,mx,my;
    private int hp=100,ammo=24,kills,score,wave=1,best;
    private int combo,comboBest;
    private long comboAt,lastFrame,lastSpawn,lastShot,lastDamage,lastDash,lastReload,lastMedic;
    private long dashUntil,damageFlash,toastUntil;
    private String toast="";
    private boolean started,dead,paused,networkMode,fireHeld,reloading;
    private int joyId=-1,fireId=-1;
    private float remoteX=-100,remoteY=-100;
    private boolean remoteVisible;
    private volatile String networkStatus="LOCAL PLAY • READY";
    private boolean saved;
    private float worldTime;
    private float viewScale=1f,viewOffsetX,viewOffsetY;
    private int waveKills;
    private int waveGoal=12;
    private boolean bossSpawned,campaignWon;
    private final RectF tmp=new RectF();

    private static final class Enemy {
        float x,y,r,speed,hp,maxHp,phase;
        long hitUntil,nextAttackAt,windupUntil;
        int type;
        Enemy(float x,float y,int type,int wave){
            this.x=x;this.y=y;this.type=type;phase=(float)Math.random()*6.28f;
            nextAttackAt=SystemClock.uptimeMillis()+900;
            r=type==3?34:type==2?24:type==1?18:15;
            speed=(type==3?26:type==2?34:type==1?78:53)+Math.min(24,wave*1.0f);
            maxHp=hp=(type==3?72:type==2?12:type==1?4.5f:2.3f)+wave*(type==3?2.2f:type==2?.8f:.32f);
        }
    }
    private static final class Bullet {
        float x,y,vx,vy,damage,life=1.45f;
        Bullet(float x,float y,float vx,float vy,float damage){this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.damage=damage;}
    }
    private static final class Particle {
        float x,y,vx,vy,life,max,size;
        int color;
        Particle(float x,float y,float vx,float vy,float life,float size,int color){
            this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.life=this.max=life;this.size=size;this.color=color;
        }
    }
    private static final class Pickup {
        float x,y,life=12;
        int type;
        Pickup(float x,float y,int type){this.x=x;this.y=y;this.type=type;}
    }

    public ZombieGameView(Context c){
        super(c);
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        setFocusable(true);
        prefs=c.getSharedPreferences("odd_zombies",Context.MODE_PRIVATE);
        best=prefs.getInt("best_score",0);
        playerSprite=loadSprite("kenney/player.png");
        playerHoldSprite=loadSprite("kenney/player_hold.png");
        enemySprite=loadSprite("kenney/enemy.png");
        floorTile=loadSprite("kenney/tile.png");
        scoutWalk=loadSprite("generated/scout_walk_4x4.png");
        tankWalk=loadSprite("generated/tank_walk_4x4.png");
        medicWalk=loadSprite("generated/medic_walk_4x4.png");
        drifterWalk=loadSprite("generated/drifter_walk_4x4.png");
        runnerWalk=loadSprite("generated/runner_walk_4x4.png");
        bruteWalk=loadSprite("generated/brute_walk_4x4.png");
        propAtlas=loadSprite("generated/industrial_props_4x2.png");
        ToneGenerator tg=null;
        try{tg=new ToneGenerator(AudioManager.STREAM_MUSIC,45);}catch(Exception ignored){}
        tones=tg;
        multiplayer=new LocalMultiplayer(new LocalMultiplayer.Listener(){
            @Override public void onStatus(String s){
                networkStatus=s;
                if(s.startsWith("CONNECTED")&&!started){networkMode=true;startRun();}
                invalidate();
            }
            @Override public void onRemotePlayer(float x,float y,int h,boolean visible){
                remoteX=x;remoteY=y;remoteVisible=visible;invalidate();
            }
        });
        setKeepScreenOn(true);
    }

    @Override protected void onDraw(Canvas raw){
        super.onDraw(raw);
        viewScale=Math.min(getWidth()/(float)W,getHeight()/(float)H);
        viewOffsetX=(getWidth()-W*viewScale)/2f;
        viewOffsetY=(getHeight()-H*viewScale)/2f;
        raw.save();raw.translate(viewOffsetX,viewOffsetY);raw.scale(viewScale,viewScale);
        worldTime=SystemClock.uptimeMillis()/1000f;
        if(!started){drawMenuBackdrop(raw);drawMenu(raw);}
        else{
            if(!dead&&!paused)updateGame();
            updateCamera();
            raw.save();raw.translate(-cameraX,-cameraY);
            drawBackdrop(raw);drawWorldActors(raw);
            raw.restore();
            drawControls(raw);
            if(SystemClock.uptimeMillis()<damageFlash){p.setColor(0x38ff382f);raw.drawRect(0,0,W,H,p);}
            drawHud(raw);
            if(paused)drawPause(raw);
            if(dead)drawGameOver(raw);
        }
        raw.restore();
        postInvalidateDelayed(16);
    }

    private void updateCamera(){
        cameraX=clamp(px-W/2f,0,WORLD_W-W);
        cameraY=clamp(py-H/2f,0,WORLD_H-H);
    }

    private void drawMenuBackdrop(Canvas c){
        c.drawColor(BG);
        if(floorTile!=null){
            p.setAlpha(255);p.setFilterBitmap(false);
            for(int y=0;y<H;y+=96)for(int x=0;x<W;x+=96)
                c.drawBitmap(floorTile,null,new RectF(x,y,x+96,y+96),p);
            p.setColor(0xc0081014);c.drawRect(0,0,W,H,p);
        }
        p.setColor(0x33445a56);p.setStrokeWidth(1.4f);
        for(int x=0;x<W;x+=96)c.drawLine(x,0,x,H,p);
        for(int y=0;y<H;y+=96)c.drawLine(0,y,W,y,p);
    }

    private static final float[][] MAP_PROPS={
        {0,350,270,76,76},{1,460,270,54,80},{3,1100,200,86,76},{4,1280,300,64,70},
        {0,550,770,76,76},{5,1180,700,132,90},{2,820,480,130,58},{6,900,930,170,82},
        {7,300,850,75,75},{0,1480,900,76,76},{1,1450,250,54,80},{2,600,1020,150,58},
        {3,250,520,90,80},{4,1510,480,66,75},{0,960,590,76,76},{1,1030,590,54,80}
    };

    private void drawBackdrop(Canvas c){
        c.drawColor(BG);
        if(floorTile!=null){
            p.setAlpha(255);p.setFilterBitmap(false);
            int sx=Math.max(0,(int)(cameraX/96)*96),sy=Math.max(0,(int)(cameraY/96)*96);
            int ex=Math.min(WORLD_W,(int)(cameraX+W+96)),ey=Math.min(WORLD_H,(int)(cameraY+H+96));
            for(int y=sy;y<ey;y+=96)for(int x=sx;x<ex;x+=96)
                c.drawBitmap(floorTile,null,new RectF(x,y,x+96,y+96),p);
            p.setColor(0x92081118);p.setStyle(Paint.Style.FILL);
            c.drawRect(cameraX,cameraY,cameraX+W,cameraY+H,p);
        }
        p.setColor(0x33445a56);p.setStrokeWidth(1.2f);
        for(int x=(int)(cameraX/192)*192;x<cameraX+W+192;x+=192)c.drawLine(x,cameraY,x,cameraY+H,p);
        for(int y=(int)(cameraY/192)*192;y<cameraY+H+192;y+=192)c.drawLine(cameraX,y,cameraX+W,y,p);
        p.setColor(0xff263b36);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(18);
        c.drawRect(10,10,WORLD_W-10,WORLD_H-10,p);p.setStyle(Paint.Style.FILL);
        p.setColor(0x667c8c72);p.setStrokeWidth(3);
        for(int y=170;y<WORLD_H-120;y+=250){c.drawLine(70,y,460,y,p);c.drawLine(1300,y,WORLD_W-70,y,p);}
        for(float[] v:MAP_PROPS)drawPropTile(c,(int)v[0],v[1],v[2],v[3],v[4]);
        for(int i=0;i<6;i++){
            float pulse=.5f+.5f*(float)Math.sin(worldTime*2+i);
            p.setColor((int)(pulse*80)<<24|0xffffbd69);c.drawCircle(120+i*300,112,5,p);
        }
    }

    private void drawPropTile(Canvas c,int index,float x,float y,float w,float h){
        if(propAtlas==null){drawProp(c,x,y,w,h,0xff39464a,0xff82908a);return;}
        int sx=(index%4)*96,sy=(index/4)*96;
        Rect src=new Rect(sx,sy,sx+96,sy+96);
        RectF dst=new RectF(x,y,x+w,y+h);
        p.setAlpha(255);p.setFilterBitmap(true);p.setColorFilter(null);
        c.drawBitmap(propAtlas,src,dst,p);
    }

    private boolean isBlocked(float x,float y,float radius){
        for(float[] v:MAP_PROPS){
            int type=(int)v[0];if(type==4||type==7)continue;
            float left=v[1],top=v[2],right=left+v[3],bottom=top+v[4];
            float nx=Math.max(left,Math.min(x,right)),ny=Math.max(top,Math.min(y,bottom));
            if(dist(x,y,nx,ny)<radius)return true;
        }
        return false;
    }

    private void drawMenu(Canvas c){
        // Brand mark: broken containment ring and three eyes.
        p.setColor(0xffc7e36b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);
        c.drawArc(423,34,537,148,205,275,false,p);
        p.setColor(0xffe8b66c);c.drawArc(423,34,537,148,25,75,false,p);
        p.setStyle(Paint.Style.FILL);
        circle(c,460,88,7,ACID);circle(c,480,78,7,ACID);circle(c,500,88,7,ACID);
        text(c,"ODD ZOMBIES",480,178,55,TEXT,true);
        text(c,"THE LAST SHIFT",480,207,16,ACID,true);
        text(c,"SURVIVE THE NIGHT. KEEP YOURSELF HUMAN.",480,232,12,0xff9baea4,false);
        text(c,"CHOOSE YOUR SURVIVOR",480,270,15,0xffc6d1c1,true);
        for(int i=0;i<3;i++){
            float x=183+i*205;
            boolean chosen=i==selectedHero;
            box(c,x,290,184,92,chosen?0xff263b31:PANEL,chosen?ACID:0xff34464a);
            drawHero(c,x+92,319,i);
            text(c,HERO[i],x+92,355,16,TEXT,true);
            text(c,HERO_DESC[i],x+92,371,9,0xffa8b7a5,false);
        }
        box(c,346,397,268,52,0xff304832,ACID);
        text(c,"START SURVIVAL",480,430,21,TEXT,true);
        text(c,"ONE QUARANTINED DISTRICT  •  FIVE SHIFTS",480,485,14,0xffb1c1af,true);
        text(c,"BEST RUN  "+best+"     •     HYBRID 2D",480,523,11,0xff9cae9e,false);
        text(c,"SINGLE PLAYER  •  OFFLINE",480,538,10,ACID,false);
    }

    private void drawHero(Canvas c,float x,float y,int hero){
        float scale=hero==1?1.16f:hero==2?1.04f:1f;
        int direction=playerFacing;
        if(Math.hypot(mx,my)>.12f)direction=directionRow(mx,my);
        else if(fireHeld){
            Enemy target=nearestEnemy();
            if(target!=null)direction=directionRow(target.x-x,target.y-y);
        }
        int frame=Math.hypot(mx,my)>.12f?((int)(worldTime*8f)&3):0;
        Bitmap selected=hero==1?tankWalk:hero==2?medicWalk:scoutWalk;
        if(selected!=null)drawSheetFrame(c,selected,frame,direction,x,y,44*scale,58*scale);
        else{
            Bitmap sprite=(fireHeld&&playerHoldSprite!=null)?playerHoldSprite:playerSprite;
            if(sprite!=null)drawSprite(c,sprite,x,y,42*scale,54*scale,(float)Math.toDegrees(Math.atan2(my,mx)));
            else drawSurvivorFallback(c,x,y,hero);
        }
        if(fireHeld){
            Enemy target=nearestEnemy();
            float dx=target==null?1:target.x-x,dy=target==null?0:target.y-y;
            float d=Math.max(1,(float)Math.hypot(dx,dy));
            p.setColor(0x99ffd18a);p.setStrokeWidth(3);
            c.drawLine(x+dx/d*17,y+dy/d*17,x+dx/d*29,y+dy/d*29,p);
            if(((int)(worldTime*18)&1)==0)circle(c,x+dx/d*31,y+dy/d*31,4,0xffffe0a1);
        }
        if(hero==1){p.setColor(0xffd58d66);p.setStrokeWidth(3);c.drawLine(x-11,y-18,x+11,y-18,p);}
        if(hero==2){p.setColor(0xff80c7ad);c.drawCircle(x+16,y-16,3,p);}
    }

    private Enemy nearestEnemy(){
        Enemy target=null;float nearest=Float.MAX_VALUE;
        for(Enemy e:enemies){float d=dist(px,py,e.x,e.y);if(d<nearest){nearest=d;target=e;}}
        return target;
    }

    private int directionRow(float dx,float dy){
        if(Math.abs(dx)>Math.abs(dy))return dx<0?1:2;
        return dy>0?0:3;
    }

    private void drawSheetFrame(Canvas c,Bitmap sheet,int column,int row,float x,float y,float width,float height){
        if(sheet==null)return;
        int fw=sheet.getWidth()/4,fh=sheet.getHeight()/4;
        Rect src=new Rect((column&3)*fw,(row&3)*fh,((column&3)+1)*fw,((row&3)+1)*fh);
        RectF dst=new RectF(x-width/2f,y-height/2f,x+width/2f,y+height/2f);
        p.setAlpha(255);p.setFilterBitmap(true);p.setColorFilter(null);
        c.drawBitmap(sheet,src,dst,p);
    }

    private void drawSurvivorFallback(Canvas c,float x,float y,int hero){
        circle(c,x,y,18,HERO_COLOR[hero]);
        circle(c,x-6,y-3,3,0xff172126);circle(c,x+6,y-3,3,0xff172126);
        box(c,x-15,y+5,30,17,0xff495746,0xff172126);
    }

    private void startRun(){
        started=true;dead=false;paused=false;saved=false;
        lastFrame=lastSpawn=SystemClock.uptimeMillis();
        lastMedic=lastFrame;lastDamage=lastShot=lastDash=0;
        ammo=ammoCapacity();updateCamera();
        invalidate();
    }

    private void updateGame(){
        long now=SystemClock.uptimeMillis();
        float dt=Math.min(.04f,Math.max(.001f,(now-lastFrame)/1000f));
        lastFrame=now;
        float speed=selectedHero==0?255:selectedHero==1?178:218;
        if(now<dashUntil)speed*=2.35f;
        float nextX=clamp(px+mx*speed*dt,28,WORLD_W-28);
        if(!isBlocked(nextX,py,14))px=nextX;
        float nextY=clamp(py+my*speed*dt,76,WORLD_H-28);
        if(!isBlocked(px,nextY,14))py=nextY;
        if(Math.hypot(mx,my)>.12f)playerFacing=directionRow(mx,my);
        if(selectedHero==2&&now-lastMedic>7000&&hp<100){hp=Math.min(100,hp+2);lastMedic=now;showToast("MEDIC PASSIVE +2");}
        if(fireHeld&&!reloading&&now-lastShot>shotInterval()){
            if(ammo>0){shoot();ammo--;lastShot=now;}
            else beginReload();
        }
        if(reloading&&now-lastReload>1050){ammo=ammoCapacity();reloading=false;sound(3);}
        if(!bossSpawned&&now-lastSpawn>Math.max(310,1250-wave*42)){
            spawnEnemy();lastSpawn=now;
        }
        if(kills>=wave*waveGoal&&!bossSpawned){
            spawnBoss();bossSpawned=true;
            showToast("ELITE MUTANT INBOUND");
        }
        if(bossSpawned&&enemies.isEmpty()){
            if(wave>=5){campaignWon=true;showToast("CAMPAIGN SECURED");finishRun();}
            else{wave++;waveKills=0;bossSpawned=false;hp=Math.min(100,hp+18);ammo=ammoCapacity();
                showToast("SHIFT "+wave+" • SUPPLY RESTORED");sound(4);}
        }
        updateBullets(dt);
        updateEnemies(dt,now);
        updatePickups(dt);
        updateParticles(dt);
        if(combo>0&&now-comboAt>2400)combo=0;
    }

    private void spawnEnemy(){
        int side=rng.nextInt(4);
        float x=side==0?cameraX+26:side==1?cameraX+W-26:cameraX+65+rng.nextInt(W-130);
        float y=side==2?cameraY+72:side==3?cameraY+H-26:cameraY+92+rng.nextInt(H-184);
        x=clamp(x,24,WORLD_W-24);y=clamp(y,68,WORLD_H-24);
        float roll=rng.nextFloat();
        int type=roll<Math.min(.18f,.05f+wave*.01f)?2:roll<Math.min(.42f,.16f+wave*.02f)?1:0;
        if(isBlocked(x,y,24)){x=clamp(x+85,24,WORLD_W-24);y=clamp(y+60,68,WORLD_H-24);}
        enemies.add(new Enemy(x,y,type,wave));
        if(enemies.size()>52)enemies.remove(0);
    }
    private void spawnBoss(){
        int side=rng.nextInt(4);
        float x=side==0?cameraX+34:side==1?cameraX+W-34:cameraX+W/2f;
        float y=side==2?cameraY+84:side==3?cameraY+H-34:cameraY+H/2f;
        x=clamp(x,40,WORLD_W-40);y=clamp(y,85,WORLD_H-40);
        if(isBlocked(x,y,36))x=clamp(x+120,40,WORLD_W-40);
        enemies.add(new Enemy(x,y,3,wave));
    }

    private long shotInterval(){long[] rates={170,620,92,780};return rates[weapon];}
    private int ammoCapacity(){int[] caps={24,6,30,4};return caps[weapon];}

    private void shoot(){
        Enemy target=nearestEnemy();
        float dx=target==null?1:target.x-px,dy=target==null?0:target.y-py;
        float base=(float)Math.atan2(dy,dx);
        int pellets=weapon==1?5:1;
        float spread=weapon==1?.18f:weapon==2?.035f:.012f;
        float speed=weapon==3?420:weapon==1?500:weapon==2?620:570;
        float damage=weapon==3?5.2f:weapon==1?1.0f:weapon==2?1.05f:1.65f;
        for(int i=0;i<pellets;i++){
            float offset=pellets==1?(rng.nextFloat()-.5f)*spread:(i-(pellets-1)/2f)*spread;
            float angle=base+offset;
            bullets.add(new Bullet(px,py,(float)Math.cos(angle)*speed,(float)Math.sin(angle)*speed,damage));
        }
        burst(px+(float)Math.cos(base)*20,py+(float)Math.sin(base)*20,weapon==1?7:4,weapon==3?0xffff985e:GOLD);
        sound(1);
    }

    private void beginReload(){
        if(!reloading&&ammo<ammoCapacity()){reloading=true;lastReload=SystemClock.uptimeMillis();showToast("RELOADING");sound(2);}
    }

    private void updateBullets(float dt){
        for(Iterator<Bullet> it=bullets.iterator();it.hasNext();){
            Bullet b=it.next();b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt;
            boolean hit=false;
            for(Iterator<Enemy> ei=enemies.iterator();ei.hasNext();){
                Enemy e=ei.next();
                if(dist(b.x,b.y,e.x,e.y)<e.r+5){
                    e.hp-=b.damage*(selectedHero==1?1.18f:1f);e.hitUntil=SystemClock.uptimeMillis()+110;hit=true;
                    burst(b.x,b.y,4,0xffffd78a);
                    if(e.hp<=0){
                        ei.remove();kills++;waveKills++;
                        int points=e.type==3?500:e.type==2?95:e.type==1?55:20;
                        combo++;comboAt=SystemClock.uptimeMillis();comboBest=Math.max(comboBest,combo);
                        score+=points+Math.min(200,combo*3);
                        if(kills%8==0)hp=Math.min(100,hp+3);
                        if(rng.nextFloat()<.18f)pickups.add(new Pickup(e.x,e.y,rng.nextInt(2)));
                        sound(e.type>=2?5:4);
                    }
                    break;
                }
            }
            if(hit||b.life<=0||b.x<0||b.x>WORLD_W||b.y<0||b.y>WORLD_H)it.remove();
        }
    }

    private void updateEnemies(float dt,long now){
        for(Enemy e:enemies){
            float dx=px-e.x,dy=py-e.y,d=Math.max(1,(float)Math.hypot(dx,dy));
            float nx=e.x+dx/d*e.speed*dt;
            if(!isBlocked(nx,e.y,e.r*.72f))e.x=nx;
            float ny=e.y+dy/d*e.speed*dt;
            if(!isBlocked(e.x,ny,e.r*.72f))e.y=ny;
            e.phase+=dt*5.5f;
            if(d<e.r+48&&e.windupUntil==0&&now>=e.nextAttackAt){
                e.windupUntil=now+260;
            }
            if(e.windupUntil>0&&now>=e.windupUntil){
                if(d<e.r+38){
                    int damage=e.type==3?22:e.type==2?14:e.type==1?9:6;
                    hp=Math.max(0,hp-damage);damageFlash=now+180;
                    burst(px,py,8,0xffff6858);sound(6);
                    if(hp<=0)finishRun();
                }
                e.windupUntil=0;e.nextAttackAt=now+(e.type==3?1350:1050);
            }
        }
    }

    private void updatePickups(float dt){
        for(Iterator<Pickup> it=pickups.iterator();it.hasNext();){
            Pickup d=it.next();d.life-=dt;
            if(dist(px,py,d.x,d.y)<34){
                if(d.type==0){hp=Math.min(100,hp+25);showToast("MED KIT +25");}
                else{ammo=ammoCapacity();reloading=false;showToast("AMMO REFILL");}
                sound(4);burst(d.x,d.y,12,d.type==0?0xff80c7ad:GOLD);it.remove();
            }else if(d.life<=0)it.remove();
        }
    }

    private void burst(float x,float y,int count,int color){
        for(int i=0;i<count;i++){
            double a=rng.nextDouble()*Math.PI*2;float v=25+rng.nextFloat()*125;
            particles.add(new Particle(x,y,(float)Math.cos(a)*v,(float)Math.sin(a)*v,.25f+rng.nextFloat()*.4f,2+rng.nextFloat()*3,color));
        }
    }
    private void updateParticles(float dt){
        for(Iterator<Particle> it=particles.iterator();it.hasNext();){
            Particle a=it.next();a.x+=a.vx*dt;a.y+=a.vy*dt;a.vx*=.96f;a.vy*=.96f;a.life-=dt;if(a.life<=0)it.remove();
        }
        if(particles.size()>240)particles.subList(0,particles.size()-240).clear();
    }

    private void drawWorldActors(Canvas c){
        for(Particle a:particles){
            p.setColor(a.color);p.setAlpha((int)(255*Math.max(0,a.life/a.max)));
            c.drawCircle(a.x,a.y,a.size,p);
        }
        p.setAlpha(255);
        for(Pickup d:pickups){
            int col=d.type==0?0xff80c7ad:GOLD;
            circle(c,d.x,d.y,13,col);text(c,d.type==0?"+":"A",d.x,d.y+5,14,0xff142126,true);
        }
        for(Bullet b:bullets){
            p.setColor(0xbaffd17c);p.setStrokeWidth(3);
            c.drawLine(b.x-b.vx*.035f,b.y-b.vy*.035f,b.x,b.y,p);
            circle(c,b.x,b.y,weapon==3?5:3.5f,weapon==3?0xffff9759:GOLD);
        }
        for(Enemy e:enemies)drawEnemy(c,e);
        drawHero(c,px,py,selectedHero);
    }

    private void drawEnemy(Canvas c,Enemy e){
        float bob=(float)Math.sin(e.phase)*2.2f;
        int direction=directionRow(px-e.x,py-e.y),frame=((int)(e.phase*1.35f)&3);
        float scale=e.type==3?1.82f:e.type==2?1.35f:e.type==1?1.08f:1f;
        Bitmap infected=e.type==1?runnerWalk:e.type>=2?bruteWalk:drifterWalk;
        if(infected!=null)drawSheetFrame(c,infected,frame,direction,e.x,e.y+bob,42*scale,56*scale);
        else if(enemySprite!=null)drawSprite(c,enemySprite,e.x,e.y+bob,38*scale,48*scale,(float)Math.toDegrees(Math.atan2(py-e.y,px-e.x)));
        else drawEnemyFallback(c,e);
        if(SystemClock.uptimeMillis()<e.hitUntil){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xffffdc9a);
            c.drawCircle(e.x,e.y,e.r+4,p);p.setStyle(Paint.Style.FILL);
        }
        if(e.type>0){
            box(c,e.x-e.r,e.y-e.r-13,e.r*2,5,0xff27332e,0xff27332e);
            int color=e.type==3?0xffff875d:e.type==2?0xffc58e54:ACID;
            box(c,e.x-e.r,e.y-e.r-13,e.r*2*Math.max(0,e.hp/e.maxHp),5,color,color);
        }
        if(e.windupUntil>SystemClock.uptimeMillis()){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xccff9b5e);
            c.drawCircle(e.x,e.y,e.r+10,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0x99ff9b5e);p.setStrokeWidth(2);c.drawLine(e.x,e.y,px,py,p);
        }
        if(e.type==3)text(c,"BRUTE",e.x,e.y-e.r-20,11,0xffffb36e,true);
    }
    private void drawEnemyFallback(Canvas c,Enemy e){
        circle(c,e.x,e.y,e.r,e.type==3?0xff70433f:e.type==2?0xff6a7950:0xff4f7958);
        circle(c,e.x-e.r*.32f,e.y-4,3.5f,0xffe5c56e);
        circle(c,e.x+e.r*.32f,e.y-4,3.5f,0xffff765e);
    }

    private void drawControls(Canvas c){
        circle(c,112,455,65,0x663d5751);circle(c,112,455,40,0x66516b61);
        circle(c,112+mx*25,455+my*25,17,0xffc7d8a5);
        box(c,770,416,150,90,0xff304936,ACID);text(c,"FIRE",845,471,24,TEXT,true);
        box(c,604,438,112,60,PANEL2,0xff779581);text(c,"DASH",660,475,16,TEXT,true);
        box(c,464,438,112,60,PANEL2,0xff779581);text(c,"RELOAD",520,475,14,TEXT,true);
        box(c,340,438,108,60,PANEL2,0xff779581);text(c,"WEAPON",394,461,13,TEXT,true);text(c,WEAPONS[weapon],394,482,11,GOLD,true);
    }

    private void drawHud(Canvas c){
        box(c,18,12,924,39,PANEL,0xff354a47);
        text(c,"SHIFT "+wave,92,38,17,TEXT,true);
        text(c,"KILLS "+kills,222,38,16,TEXT,true);
        text(c,"SCORE "+score,370,38,16,TEXT,true);
        text(c,WEAPONS[weapon]+"  "+(reloading?"...":ammo+"/"+ammoCapacity()),535,38,14,GOLD,true);
        text(c,"BEST "+best,685,38,14,0xffb9c99f,true);
        box(c,775,25,126,11,0xff35433c,0xff35433c);
        box(c,775,25,126*hp/100f,11,hp>35?ACID:0xffff715e,hp>35?ACID:0xffff715e);
        box(c,908,14,26,26,PANEL2,0xff81968a);text(c,paused?"▶":"Ⅱ",921,33,13,TEXT,true);
        if(combo>=3)text(c,"STREAK  x"+combo,480,76,16,GOLD,true);
        if(bossSpawned)text(c,"ELITE MUTANT • DEFEAT IT TO CLEAR THE SHIFT",480,98,12,0xffffa66f,true);
        if(toast.length()>0&&SystemClock.uptimeMillis()<toastUntil){
            box(c,355,112,250,34,0xee1d3029,ACID);text(c,toast,480,135,13,TEXT,true);
        }
    }

    private void drawPause(Canvas c){
        p.setColor(0xc9081014);c.drawRect(0,0,W,H,p);
        text(c,"SHIFT PAUSED",480,220,42,TEXT,true);
        text(c,"TAKE A BREATH. THE NIGHT IS WAITING.",480,258,15,0xffa8b9a7,false);
        box(c,350,300,260,60,0xff304936,ACID);text(c,"RESUME",480,338,21,TEXT,true);
        box(c,350,374,260,48,PANEL2,0xff718a7c);text(c,"RESTART RUN",480,405,16,TEXT,true);
    }

    private void finishRun(){
        dead=true;fireHeld=false;mx=my=0;
        if(!saved){
            if(score>best){best=score;prefs.edit().putInt("best_score",best).apply();}
            saved=true;
        }
        sound(7);
    }
    private void drawGameOver(Canvas c){
        p.setColor(0xd9080d12);c.drawRect(0,0,W,H,p);
        text(c,campaignWon?"CAMPAIGN CLEARED":"SHIFT OVER",480,190,44,campaignWon?ACID:0xffffbd69,true);
        text(c,campaignWon?"THE DISTRICT IS SECURE.":"YOU HELD THE LINE.",480,220,15,0xffb8c8b6,true);
        text(c,"KILLS  "+kills+"     SCORE  "+score+"     BEST  "+best,480,264,20,TEXT,true);
        text(c,"BEST STREAK  x"+comboBest,480,290,13,ACID,false);
        box(c,350,324,260,62,0xff304936,ACID);text(c,"PLAY AGAIN",480,363,21,TEXT,true);
        box(c,350,399,260,45,PANEL2,0xff718a7c);text(c,"MAIN MENU",480,428,15,TEXT,true);
    }

    private void showToast(String s){toast=s;toastUntil=SystemClock.uptimeMillis()+1800;}
    private void sound(int tone){
        if(tones==null)return;
        try{
            int t=tone==1?ToneGenerator.TONE_PROP_BEEP:
                tone==2?ToneGenerator.TONE_DTMF_5:
                tone==3?ToneGenerator.TONE_PROP_ACK:
                tone==4?ToneGenerator.TONE_PROP_BEEP2:
                tone==5?ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD:
                tone==6?ToneGenerator.TONE_PROP_NACK:ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK;
            tones.startTone(t,65);
        }catch(Exception ignored){}
    }

    private Bitmap loadSprite(String path){
        try(java.io.InputStream in=getContext().getAssets().open(path)){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inScaled=false;
            return BitmapFactory.decodeStream(in,null,opts);
        }catch(Exception ex){return null;}
    }
    private void drawSprite(Canvas c,Bitmap bitmap,float x,float y,float width,float height,float angle){
        if(bitmap==null)return;
        c.save();c.rotate(angle,x,y);
        p.setAlpha(255);p.setFilterBitmap(true);
        RectF dst=new RectF(x-width/2f,y-height/2f,x+width/2f,y+height/2f);
        c.drawBitmap(bitmap,null,dst,p);
        c.restore();
    }
    private void drawProp(Canvas c,float x,float y,float w,float h,int fill,int edge){
        p.setStyle(Paint.Style.FILL);p.setColor(0x55000000);c.drawRoundRect(x+4,y+5,x+w+4,y+h+5,5,5,p);
        p.setColor(fill);c.drawRoundRect(x,y,x+w,y+h,5,5,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(edge);c.drawRoundRect(x,y,x+w,y+h,5,5,p);
        p.setColor(0x668c9a8e);c.drawLine(x+6,y+7,x+w-6,y+h-7,p);c.drawLine(x+w-6,y+7,x+6,y+h-7,p);
        p.setStyle(Paint.Style.FILL);
    }

    private void box(Canvas c,float x,float y,float w,float h,int fill,int stroke){
        p.setStyle(Paint.Style.FILL);p.setColor(fill);c.drawRoundRect(x,y,x+w,y+h,10,10,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(stroke);c.drawRoundRect(x,y,x+w,y+h,10,10,p);p.setStyle(Paint.Style.FILL);
    }
    private void circle(Canvas c,float x,float y,float r,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,r,p);}
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){
        p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,p);
    }
    private float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    private float dist(float x1,float y1,float x2,float y2){return (float)Math.hypot(x1-x2,y1-y2);}

    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked(),index=e.getActionIndex();
        float x=(e.getX(index)-viewOffsetX)/Math.max(.001f,viewScale),y=(e.getY(index)-viewOffsetY)/Math.max(.001f,viewScale);
        if(!started){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>280&&y<390){int pick=(int)((x-183)/205);if(pick>=0&&pick<3)selectedHero=pick;}
                else if(y>390&&y<455&&x>300&&x<660){networkMode=false;startRun();}
                else if(y>455&&x>190&&x<460){networkMode=true;started=true;startRun();multiplayer.startHost();showToast("HOST STARTING");}
                else if(y>455&&x>500&&x<770){networkMode=true;multiplayer.discoverAndJoin();}
                invalidate();return true;
            }
            return true;
        }
        if(paused){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>285&&y<365&&x>320&&x<640){paused=false;lastFrame=SystemClock.uptimeMillis();}
                else if(y>370&&y<435&&x>320&&x<640){resetRun();startRun();}
            }
            return true;
        }
        if(dead){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>315&&y<390&&x>320&&x<640){resetRun();startRun();}
                else if(y>395&&y<455&&x>320&&x<640){started=false;dead=false;networkMode=false;multiplayer.disconnect();}
            }
            return true;
        }
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            int id=e.getPointerId(index);
            if(y<52&&x>890){paused=true;fireHeld=false;mx=my=0;return true;}
            if(x<245&&y>365){joyId=id;setJoystick(e,index);}
            else if(x>745&&y>395){fireId=id;fireHeld=true;}
            else if(x>590&&x<730&&y>420){
                long now=SystemClock.uptimeMillis();
                if(now-lastDash>1900){dashUntil=now+260;lastDash=now;burst(px,py,9,ACID);sound(3);}
            }else if(x>450&&x<585&&y>420){beginReload();}
            else if(x>335&&x<450&&y>420){weapon=(weapon+1)%WEAPONS.length;ammo=Math.min(ammo,ammoCapacity());showToast(WEAPONS[weapon]);}
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE){
            if(joyId!=-1){int j=e.findPointerIndex(joyId);if(j>=0)setJoystick(e,j);}
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            if(action==MotionEvent.ACTION_CANCEL){joyId=fireId=-1;mx=my=0;fireHeld=false;return true;}
            int id=e.getPointerId(index);
            if(id==joyId){joyId=-1;mx=my=0;}
            if(id==fireId){fireId=-1;fireHeld=false;}
            return true;
        }
        return true;
    }

    private void setJoystick(MotionEvent e,int index){
        float x=(e.getX(index)-viewOffsetX)/Math.max(.001f,viewScale),y=(e.getY(index)-viewOffsetY)/Math.max(.001f,viewScale);
        mx=clamp((x-112)/62f,-1,1);my=clamp((y-455)/62f,-1,1);
        float d=(float)Math.hypot(mx,my);if(d>1){mx/=d;my/=d;}
    }
    public boolean handleBackPressed(){
        if(!started)return false;
        if(dead){started=false;dead=false;networkMode=false;multiplayer.disconnect();}
        else paused=!paused;
        fireHeld=false;mx=my=0;lastFrame=SystemClock.uptimeMillis();invalidate();
        return true;
    }

    private void resetRun(){
        enemies.clear();bullets.clear();particles.clear();pickups.clear();
        px=WORLD_W/2f;py=WORLD_H/2f;cameraX=cameraY=0;hp=100;weapon=0;ammo=ammoCapacity();kills=score=0;wave=1;combo=comboBest=waveKills=0;
        bossSpawned=false;campaignWon=false;dead=paused=false;saved=false;reloading=false;fireHeld=false;
        joyId=fireId=-1;mx=my=0;remoteVisible=false;
    }
    @Override protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();multiplayer.close();if(tones!=null)tones.release();setKeepScreenOn(false);
    }
}
