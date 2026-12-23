package com.oddzombies.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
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
    private static final int BG=0xff080e13, PANEL=0xff111d23, PANEL2=0xff1a2b30;
    private static final int ACID=0xffc7e36b, GOLD=0xffffbd69, TEXT=0xffe9efdf;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Bitmap playerSprite, playerHoldSprite, enemySprite, floorTile;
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
    private int selectedHero;
    private float px=480,py=280,mx,my;
    private int hp=100,ammo=18,kills,score,wave=1,best;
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
    private boolean bossSpawned;
    private final RectF tmp=new RectF();

    private static final class Enemy {
        float x,y,r,speed,hp,maxHp,phase;
        int type;
        Enemy(float x,float y,int type,int wave){
            this.x=x;this.y=y;this.type=type;phase=(float)Math.random()*6.28f;
            r=type==2?31:type==1?21:15;
            speed=(type==2?27:type==1?42:57)+Math.min(28,wave*1.2f);
            maxHp=hp=(type==2?23:type==1?5:2.2f)+wave*(type==2?.9f:.35f);
        }
    }
    private static final class Bullet {
        float x,y,vx,vy,life=1.45f;
        Bullet(float x,float y,float vx,float vy){this.x=x;this.y=y;this.vx=vx;this.vy=vy;}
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
        drawBackdrop(raw);
        if(!started)drawMenu(raw);
        else{
            if(!dead&&!paused)updateGame();
            drawWorldActors(raw);
            drawHud(raw);
            if(paused)drawPause(raw);
            if(dead)drawGameOver(raw);
        }
        raw.restore();
        postInvalidateDelayed(16);
    }

    private void drawBackdrop(Canvas c){
        c.drawColor(BG);
        if(floorTile!=null){
            p.setAlpha(255);p.setFilterBitmap(false);
            for(int y=0;y<H;y+=48){
                for(int x=0;x<W;x+=48){
                    c.drawBitmap(floorTile,null,new RectF(x,y,x+48,y+48),p);
                }
            }
            p.setColor(0xb9081118);p.setStyle(Paint.Style.FILL);c.drawRect(0,0,W,H,p);
        }
        // Industrial floor seams and restrained hazard markings sit above the tile texture.
        p.setColor(0x33445a56);p.setStrokeWidth(1.2f);
        for(int x=0;x<W;x+=96)c.drawLine(x,0,x,H,p);
        for(int y=0;y<H;y+=96)c.drawLine(0,y,W,y,p);
        p.setColor(0x44566b58);p.setStrokeWidth(3);
        c.drawLine(28,82,210,82,p);c.drawLine(750,82,930,82,p);
        c.drawLine(28,500,230,500,p);c.drawLine(730,500,930,500,p);
        // Props: loading crates, barriers, generator housing and warning lamps.
        drawProp(c,78,142,72,54,0xff39464a,0xff82908a);
        drawProp(c,160,142,46,46,0xff554b3c,0xffa58a62);
        drawProp(c,810,145,88,58,0xff303d43,0xff71858a);
        drawProp(c,860,230,42,68,0xff4a493d,0xffb18a4f);
        drawProp(c,110,360,62,46,0xff4b493d,0xff9c875e);
        drawProp(c,760,350,72,54,0xff39464a,0xff82908a);
        for(int i=0;i<4;i++){
            float pulse=.55f+.45f*(float)Math.sin(worldTime*2+i);
            p.setColor((int)(pulse*65)<<24|0xffffbd69);
            c.drawCircle(45+i*285,95,4,p);
        }
        p.setColor(0xff263b36);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f);
        c.drawRoundRect(12,58,948,526,18,18,p);p.setStyle(Paint.Style.FILL);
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
        box(c,205,462,245,43,PANEL2,0xff688d77);
        text(c,"HOST LOCAL GAME",327,490,15,TEXT,true);
        box(c,510,462,245,43,PANEL2,0xff688d77);
        text(c,"JOIN LOCAL GAME",632,490,15,TEXT,true);
        text(c,"BEST RUN  "+best+"     •     BUILD 0.2",480,523,11,0xff9cae9e,false);
        text(c,networkStatus,480,538,10,ACID,false);
    }

    private void drawHero(Canvas c,float x,float y,int hero){
        Bitmap sprite=(fireHeld&&playerHoldSprite!=null)?playerHoldSprite:playerSprite;
        if(sprite==null){circle(c,x,y,18,HERO_COLOR[hero]);return;}
        float scale=hero==1?1.16f:hero==2?1.04f:1f;
        float angle=(float)Math.toDegrees(Math.atan2(my,mx));
        drawSprite(c,sprite,x,y,42*scale,54*scale,angle);
        if(hero==1){p.setColor(0xffd58d66);p.setStrokeWidth(3);c.drawLine(x-11,y-18,x+11,y-18,p);}
        if(hero==2){p.setColor(0xff80c7ad);c.drawCircle(x+16,y-16,3,p);}
    }

    private void startRun(){
        started=true;dead=false;paused=false;saved=false;
        lastFrame=lastSpawn=SystemClock.uptimeMillis();
        lastMedic=lastFrame;lastDamage=lastShot=lastDash=0;
        invalidate();
    }

    private void updateGame(){
        long now=SystemClock.uptimeMillis();
        float dt=Math.min(.04f,Math.max(.001f,(now-lastFrame)/1000f));
        lastFrame=now;
        float speed=selectedHero==0?255:selectedHero==1?178:218;
        if(now<dashUntil)speed*=2.35f;
        px=clamp(px+mx*speed*dt,30,930);py=clamp(py+my*speed*dt,80,505);
        multiplayer.updateLocal(px,py,hp);
        if(selectedHero==2&&now-lastMedic>7000&&hp<100){hp=Math.min(100,hp+2);lastMedic=now;showToast("MEDIC PASSIVE +2");}
        if(fireHeld&&!reloading&&now-lastShot>(selectedHero==0?175:selectedHero==1?285:235)){
            if(ammo>0){shoot();ammo--;lastShot=now;}
            else beginReload();
        }
        if(reloading&&now-lastReload>1050){ammo=18;reloading=false;sound(3);}
        if(now-lastSpawn>Math.max(310,1250-wave*42)){
            spawnEnemy();lastSpawn=now;
        }
        if(kills>=wave*waveGoal&&!bossSpawned){
            spawnBoss();bossSpawned=true;
            showToast("ELITE MUTANT INBOUND");
        }
        if(bossSpawned&&enemies.isEmpty()){
            wave++;waveKills=0;bossSpawned=false;hp=Math.min(100,hp+18);ammo=18;
            showToast("WAVE "+wave+" • SUPPLY RESTORED");
            sound(4);
        }
        updateBullets(dt);
        updateEnemies(dt,now);
        updatePickups(dt);
        updateParticles(dt);
        if(combo>0&&now-comboAt>2400)combo=0;
    }

    private void spawnEnemy(){
        int side=rng.nextInt(4);
        float x=side==0?24:side==1?936:rng.nextInt(W);
        float y=side==2?75:side==3?510:80+rng.nextInt(425);
        int type=rng.nextFloat()<Math.min(.38f,.08f+wave*.025f)?1:0;
        enemies.add(new Enemy(x,y,type,wave));
        if(enemies.size()>52)enemies.remove(0);
    }
    private void spawnBoss(){
        int side=rng.nextInt(4);
        float x=side==0?35:side==1?925:rng.nextInt(W);
        float y=side==2?82:side==3?505:90+rng.nextInt(400);
        enemies.add(new Enemy(x,y,2,wave));
    }

    private void shoot(){
        Enemy target=null;float nearest=Float.MAX_VALUE;
        for(Enemy e:enemies){float d=dist(px,py,e.x,e.y);if(d<nearest){nearest=d;target=e;}}
        float dx=target==null?1:target.x-px,dy=target==null?0:target.y-py;
        float d=Math.max(1,(float)Math.hypot(dx,dy));
        float spread=(rng.nextFloat()-.5f)*(selectedHero==1?.12f:.045f);
        float vx=dx/d,vy=dy/d;
        float cos=(float)Math.cos(spread),sin=(float)Math.sin(spread);
        bullets.add(new Bullet(px,py,(vx*cos-vy*sin)*570,(vx*sin+vy*cos)*570));
        burst(px+vx*15,py+vy*15,3,GOLD);
        sound(1);
    }

    private void beginReload(){
        if(!reloading&&ammo<18){reloading=true;lastReload=SystemClock.uptimeMillis();showToast("RELOADING");sound(2);}
    }

    private void updateBullets(float dt){
        for(Iterator<Bullet> it=bullets.iterator();it.hasNext();){
            Bullet b=it.next();b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt;
            boolean hit=false;
            for(Iterator<Enemy> ei=enemies.iterator();ei.hasNext();){
                Enemy e=ei.next();
                if(dist(b.x,b.y,e.x,e.y)<e.r+5){
                    e.hp-=selectedHero==1?2.5f:1.45f;hit=true;
                    burst(b.x,b.y,4,0xffffd78a);
                    if(e.hp<=0){
                        ei.remove();kills++;waveKills++;
                        int points=e.type==2?350:e.type==1?55:20;
                        combo++;comboAt=SystemClock.uptimeMillis();comboBest=Math.max(comboBest,combo);
                        score+=points+Math.min(200,combo*3);
                        if(kills%8==0)hp=Math.min(100,hp+3);
                        if(rng.nextFloat()<.18f)pickups.add(new Pickup(e.x,e.y,rng.nextInt(2)));
                        sound(e.type==2?5:4);
                    }
                    break;
                }
            }
            if(hit||b.life<=0||b.x<0||b.x>W||b.y<0||b.y>H)it.remove();
        }
    }

    private void updateEnemies(float dt,long now){
        for(Enemy e:enemies){
            float dx=px-e.x,dy=py-e.y,d=Math.max(1,(float)Math.hypot(dx,dy));
            e.x+=dx/d*e.speed*dt;e.y+=dy/d*e.speed*dt;e.phase+=dt*4;
            if(d<e.r+17&&now-lastDamage>620){
                int damage=e.type==2?20:e.type==1?10:6;
                hp=Math.max(0,hp-damage);lastDamage=now;damageFlash=now+160;
                burst(px,py,8,0xffff6858);sound(6);
                if(hp<=0)finishRun();
            }
        }
    }

    private void updatePickups(float dt){
        for(Iterator<Pickup> it=pickups.iterator();it.hasNext();){
            Pickup d=it.next();d.life-=dt;
            if(dist(px,py,d.x,d.y)<34){
                if(d.type==0){hp=Math.min(100,hp+25);showToast("MED KIT +25");}
                else{ammo=18;reloading=false;showToast("AMMO REFILL");}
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
        // Floor hazard markings.
        p.setColor(0x223b5545);p.setStrokeWidth(2);
        for(int i=0;i<8;i++){float x=(i*131+worldTime*18)%W;c.drawLine(x,510,x+32,510,p);}
        for(Particle a:particles){p.setColor(a.color);p.setAlpha((int)(255*Math.max(0,a.life/a.max)));c.drawCircle(a.x,a.y,a.size,p);}p.setAlpha(255);
        for(Pickup d:pickups){
            int col=d.type==0?0xff80c7ad:GOLD;
            circle(c,d.x,d.y,13,col);text(c,d.type==0?"+":"A",d.x,d.y+5,14,0xff142126,true);
        }
        for(Bullet b:bullets){circle(c,b.x,b.y,5,GOLD);circle(c,b.x,b.y,2,Color.WHITE);}
        for(Enemy e:enemies)drawEnemy(c,e);
        drawHero(c,px,py,selectedHero);
        if(remoteVisible){circle(c,remoteX,remoteY,21,0xff78bce0);text(c,"ALLY",remoteX,remoteY-28,10,0xffb5e2fa,true);}
        drawControls(c);
        if(SystemClock.uptimeMillis()<damageFlash){p.setColor(0x44ff382f);c.drawRect(0,0,W,H,p);}
    }

    private void drawEnemy(Canvas c,Enemy e){
        float bob=(float)Math.sin(e.phase)*1.8f;
        float angle=(float)Math.toDegrees(Math.atan2(py-e.y,px-e.x));
        float scale=e.type==2?1.65f:e.type==1?1.12f:1f;
        if(enemySprite!=null)drawSprite(c,enemySprite,e.x,e.y+bob,38*scale,48*scale,angle);
        else circle(c,e.x,e.y,e.r,0xff4f7958);
        if(e.type!=0){
            box(c,e.x-e.r,e.y-e.r-12,e.r*2,5,0xff27332e,0xff27332e);
            box(c,e.x-e.r,e.y-e.r-12,e.r*2*Math.max(0,e.hp/e.maxHp),5,e.type==2?0xffff8b55:ACID,e.type==2?0xffff8b55:ACID);
        }
        if(e.type==2)text(c,"ELITE",e.x,e.y-e.r-18,10,0xffffc17a,true);
    }

    private void drawControls(Canvas c){
        circle(c,112,455,65,0x663d5751);circle(c,112,455,40,0x66516b61);
        circle(c,112+mx*25,455+my*25,17,0xffc7d8a5);
        box(c,770,416,150,90,0xff304936,ACID);text(c,"FIRE",845,471,24,TEXT,true);
        box(c,604,438,112,60,PANEL2,0xff779581);text(c,"DASH",660,475,16,TEXT,true);
        box(c,464,438,112,60,PANEL2,0xff779581);text(c,"RELOAD",520,475,14,TEXT,true);
    }

    private void drawHud(Canvas c){
        box(c,18,12,924,39,PANEL,0xff354a47);
        text(c,"SHIFT "+wave,92,38,17,TEXT,true);
        text(c,"KILLS "+kills,222,38,16,TEXT,true);
        text(c,"SCORE "+score,370,38,16,TEXT,true);
        text(c,"AMMO "+(reloading?"...":ammo+"/18"),535,38,15,GOLD,true);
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
        text(c,"SHIFT OVER",480,190,44,0xffffbd69,true);
        text(c,"YOU HELD THE LINE.",480,220,15,0xffb8c8b6,true);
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
        px=480;py=280;hp=100;ammo=18;kills=score=0;wave=1;combo=comboBest=waveKills=0;
        bossSpawned=false;dead=paused=false;saved=false;reloading=false;fireHeld=false;
        joyId=fireId=-1;mx=my=0;remoteVisible=false;
    }
    @Override protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();multiplayer.close();if(tones!=null)tones.release();setKeepScreenOn(false);
    }
}
