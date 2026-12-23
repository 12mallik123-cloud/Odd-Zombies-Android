package com.oddzombies.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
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
    private static final int WORLD_W=1920,WORLD_H=1080;
    private static final int BG=0xff080e13, PANEL=0xff111d23, PANEL2=0xff1a2b30;
    private static final int ACID=0xffc7e36b, GOLD=0xffffbd69, TEXT=0xffe9efdf;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rng=new Random();
    private final ArrayList<Enemy> enemies=new ArrayList<>();
    private final ArrayList<Bullet> bullets=new ArrayList<>();
    private final ArrayList<EnemyProjectile> enemyShots=new ArrayList<>();
    private final ArrayList<Particle> particles=new ArrayList<>();
    private final ArrayList<Pickup> pickups=new ArrayList<>();
    private final ToneGenerator tones;
    private final SharedPreferences prefs;
    private final SpriteBank sprites;

    private static final String[] HERO={"SCOUT","TANK","MEDIC"};
    private static final String[] HERO_DESC={"QUICKSTEP","BRACE","FIELD PULSE"};
    private static final int[] HERO_COLOR={0xffe7b66f,0xffcf7966,0xff80c7ad};
    private static final String[] WEAPON_NAMES={"PISTOL","SMG","SHOTGUN","RIFLE"};
    private static final int[] WEAPON_MAG={12,24,6,10};
    private static final long[] WEAPON_DELAY={300,115,640,420};
    private static final float[] WEAPON_DAMAGE={1.65f,.78f,1.0f,3.5f};
    private static final float[] WEAPON_SPREAD={.035f,.13f,.42f,.012f};
    private static final int[] WEAPON_PELLETS={1,1,6,1};
    private static final float[] WEAPON_SPEED={570f,610f,440f,820f};
    private int selectedHero;
    private int weaponType;
    private final int[] weaponAmmo={12,24,6,10};
    private float px=960,py=540,mx,my;
    private float cameraX=480,cameraY=270;
    private int hp=100,ammo=12,kills,score,wave=1,best;
    private int combo,comboBest;
    private long comboAt,lastFrame,lastSpawn,lastShot,lastDamage,lastDash,lastReload,lastMedic;
    private long dashUntil,shieldUntil,damageBoostUntil,damageFlash,toastUntil;
    private String toast="";
    private int joyId=-1,fireId=-1;
    private boolean saved;
    private boolean started,dead,paused,fireHeld,reloading;
    private boolean victory;
    private int aimId=-1;
    private boolean manualAim;
    private float aimX=1f,aimY=0f;
    private float worldTime;
    private float viewScale=1f,viewOffsetX,viewOffsetY;
    private int waveKills;
    private int waveGoal=12;
    private boolean bossSpawned;
    private final RectF tmp=new RectF();

    private static final class Enemy {
        float x,y,r,speed,hp,maxHp,phase;
        long attackUntil,lastAttack,lungeUntil;
        boolean bossBurstPending;
        int type;
        Enemy(float x,float y,int type,int wave){
            this.x=x;this.y=y;this.type=type;phase=(float)Math.random()*6.28f;
            r=type==4?31:type==2?23:type==3?18:type==1?13:15;
            speed=(type==4?25:type==3?38:type==2?34:type==1?88:56)+Math.min(28,wave*1.1f);
            maxHp=hp=(type==4?30:type==3?6:type==2?13:type==1?2:3.2f)+wave*(type==4?.9f:type==2?.55f:.35f);
        }
    }
    private static final class Bullet {
        float x,y,vx,vy,life=1.45f,damage;
        Bullet(float x,float y,float vx,float vy,float damage){
            this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.damage=damage;
        }
    }
    private static final class EnemyProjectile {
        float x,y,vx,vy,life=2.2f,damage;
        EnemyProjectile(float x,float y,float vx,float vy,float damage){
            this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.damage=damage;
        }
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
        setFocusable(true);
        prefs=c.getSharedPreferences("odd_zombies",Context.MODE_PRIVATE);
        sprites=new SpriteBank(c);
        best=prefs.getInt("best_score",0);
        ToneGenerator tg=null;
        try{tg=new ToneGenerator(AudioManager.STREAM_MUSIC,45);}catch(Exception ignored){}
        tones=tg;
        setKeepScreenOn(true);
    }

    @Override protected void onDraw(Canvas raw){
        super.onDraw(raw);
        viewScale=Math.min(getWidth()/(float)W,getHeight()/(float)H);
        viewOffsetX=(getWidth()-W*viewScale)/2f;
        viewOffsetY=(getHeight()-H*viewScale)/2f;
        raw.save();raw.translate(viewOffsetX,viewOffsetY);raw.scale(viewScale,viewScale);
        worldTime=SystemClock.uptimeMillis()/1000f;
        if(!started){
            drawBackdrop(raw);
            drawMenu(raw);
        }else{
            if(!dead&&!paused)updateGame();
            drawBackdrop(raw);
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
        if(sprites!=null)sprites.drawMap(c,worldTime,cameraX,cameraY);
        p.setColor(0xff253a36);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.5f);
        c.drawRoundRect(12,58,948,526,18,18,p);p.setStyle(Paint.Style.FILL);
        // Faint night haze adds depth without masking floor or actors.
        p.setColor(0x0e8fb49b);
        c.drawRect(0,52,W,H,p);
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
        text(c,"LEFT: MOVE  •  RIGHT: AIM  •  HOLD FIRE  •  TAP AMMO TO SWAP",480,250,9,0xff91a69a,false);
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
        text(c,"ONE MORE SHIFT. ONE MORE WAVE.",480,493,13,0xff9cae9e,true);
        text(c,"OFFLINE SURVIVAL • TOUCH TO MOVE AND FIGHT",480,520,10,ACID,false);
    }

    private void drawHero(Canvas c,float x,float y,int hero){
        if(sprites!=null)sprites.drawHero(c,x,y,hero,weaponType,0,0f,.72f,worldTime);
    }

    private float aimAngle(){
        if(manualAim)return (float)Math.toDegrees(Math.atan2(aimY,aimX));
        Enemy target=null;float nearest=Float.MAX_VALUE;
        for(Enemy e:enemies){float d=dist(px,py,e.x,e.y);if(d<nearest){nearest=d;target=e;}}
        if(target!=null)return (float)Math.toDegrees(Math.atan2(target.y-py,target.x-px));
        if(Math.abs(mx)+Math.abs(my)>.05f)return (float)Math.toDegrees(Math.atan2(my,mx));
        return 0f;
    }

    private void drawPlayerSprite(Canvas c){
        int mode=reloading?3:(fireHeld?2:((Math.abs(mx)+Math.abs(my)>.08f)?1:0));
        if(sprites!=null)sprites.drawHero(c,px,py,selectedHero,weaponType,mode,aimAngle(),1.08f,worldTime);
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
        float nextX=clamp(px+mx*speed*dt,30,WORLD_W-30);
        float nextY=clamp(py+my*speed*dt,96,WORLD_H-72);
        if(!worldBlocked(nextX,py,15f))px=nextX;
        if(!worldBlocked(px,nextY,15f))py=nextY;
        cameraX=clamp(px-W/2f,0,WORLD_W-W);
        cameraY=clamp(py-H/2f,0,WORLD_H-H);
        if(selectedHero==2&&now-lastMedic>7000&&hp<100){hp=Math.min(100,hp+2);lastMedic=now;showToast("MEDIC PASSIVE +2");}
        long fireDelay=WEAPON_DELAY[weaponType]-(selectedHero==0?35:selectedHero==1?-35:0);
        if(fireHeld&&!reloading&&now-lastShot>Math.max(75,fireDelay)){
            if(ammo>0){shoot();ammo--;weaponAmmo[weaponType]=ammo;lastShot=now;}
            else beginReload();
        }
        if(reloading&&now-lastReload>1050){ammo=WEAPON_MAG[weaponType];weaponAmmo[weaponType]=ammo;reloading=false;sound(3);}
        if(now-lastSpawn>Math.max(310,1250-wave*42)){
            spawnEnemy();lastSpawn=now;
        }
        if(kills>=wave*waveGoal&&!bossSpawned){
            spawnBoss();bossSpawned=true;
            showToast("ELITE MUTANT INBOUND");
        }
        if(bossSpawned&&enemies.isEmpty()){
            if(wave>=5){
                finishVictory();
            }else{
                wave++;waveKills=0;bossSpawned=false;hp=Math.min(100,hp+18);ammo=18;
                showToast("SHIFT "+wave+" • SUPPLY RESTORED");
                sound(4);
            }
        }
        updateBullets(dt);
        updateEnemies(dt,now);
        updateEnemyShots(dt);
        updatePickups(dt);
        updateParticles(dt);
        if(combo>0&&now-comboAt>2400)combo=0;
    }

    private void spawnEnemy(){
        int side=rng.nextInt(4);
        float x=side==0?24:side==1?WORLD_W-24:rng.nextInt(WORLD_W);
        float y=side==2?75:side==3?WORLD_H-32:80+rng.nextInt(WORLD_H-160);
        float roll=rng.nextFloat();
        int type=roll<.06f?3:roll<Math.min(.24f,.12f+wave*.015f)?2:
                 roll<Math.min(.48f,.28f+wave*.02f)?1:0;
        enemies.add(new Enemy(x,y,type,wave));
        if(enemies.size()>52)enemies.remove(0);
    }
    private void spawnBoss(){
        int side=rng.nextInt(4);
        float x=side==0?35:side==1?WORLD_W-35:rng.nextInt(WORLD_W);
        float y=side==2?82:side==3?WORLD_H-35:90+rng.nextInt(WORLD_H-180);
        enemies.add(new Enemy(x,y,4,wave));
    }

    private void shoot(){
        Enemy target=null;float nearest=Float.MAX_VALUE;
        for(Enemy e:enemies){float d=dist(px,py,e.x,e.y);if(d<nearest){nearest=d;target=e;}}
        float dx=manualAim?aimX:(target==null?1:target.x-px);
        float dy=manualAim?aimY:(target==null?0:target.y-py);
        float d=Math.max(1,(float)Math.hypot(dx,dy));
        float baseX=dx/d,baseY=dy/d;
        float speed=WEAPON_SPEED[weaponType];
        float damage=WEAPON_DAMAGE[weaponType]*(selectedHero==1?1.2f:1f)*(SystemClock.uptimeMillis()<damageBoostUntil?1.7f:1f);
        int pellets=WEAPON_PELLETS[weaponType];
        float spreadWidth=WEAPON_SPREAD[weaponType];
        for(int i=0;i<pellets;i++){
            float spread=pellets==1?(rng.nextFloat()-.5f)*spreadWidth:
                    (i-(pellets-1)/2f)*spreadWidth/(pellets-1);
            float cos=(float)Math.cos(spread),sin=(float)Math.sin(spread);
            float vx=baseX*cos-baseY*sin,vy=baseX*sin+baseY*cos;
            bullets.add(new Bullet(px+vx*15,py+vy*15,vx*speed,vy*speed,damage));
        }
        burst(px+baseX*18,py+baseY*18,weaponType==2?14:4,weaponType==2?0xffffd28c:GOLD);
        sound(1);
    }

    private void beginReload(){
        if(!reloading&&ammo<WEAPON_MAG[weaponType]){reloading=true;lastReload=SystemClock.uptimeMillis();showToast("RELOADING");sound(2);}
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
                        int points=e.type==4?350:e.type==2?95:e.type==3?70:e.type==1?35:20;
                        combo++;comboAt=SystemClock.uptimeMillis();comboBest=Math.max(comboBest,combo);
                        score+=points+Math.min(200,combo*3);
                        if(kills%8==0)hp=Math.min(100,hp+3);
                        if(rng.nextFloat()<.18f)pickups.add(new Pickup(e.x,e.y,rng.nextFloat()<.10f?2:rng.nextInt(2)));
                        sound(e.type==2?5:4);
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
            float dirX=dx/d,dirY=dy/d;
            if(e.type==3){
                // Spitters hold a firing lane instead of running into the player.
                if(d<158){dirX=-dirX;dirY=-dirY;}
                else if(d<=225){dirX=0;dirY=0;}
                if(d<410&&now-e.lastAttack>2300){
                    enemyShots.add(new EnemyProjectile(e.x+dirX*12,e.y+dirY*12,
                            dx/d*275,dy/d*275,9f));
                    e.lastAttack=now;e.attackUntil=now+430;
                    burst(e.x+dirX*12,e.y+dirY*12,5,0xff9ce867);
                }
            }else if(e.type==1&&d<142&&now>e.lungeUntil){
                e.lungeUntil=now+340;e.attackUntil=now+490;
            }
            int bossPhase=e.hp/e.maxHp<.28f?2:e.hp/e.maxHp<.62f?1:0;
            if(e.type==4){
                long bossCooldown= bossPhase==2?2050:bossPhase==1?2550:3150;
                if(!e.bossBurstPending&&now-e.lastAttack>bossCooldown){
                    e.bossBurstPending=true;e.attackUntil=now+850;
                }
                if(e.bossBurstPending&&now>=e.attackUntil){
                    int shots=6+bossPhase*2;
                    float velocity=240f+bossPhase*40f;
                    for(int i=0;i<shots;i++){
                        double a=(Math.PI*2*i/shots)+(now*.00025);
                        enemyShots.add(new EnemyProjectile(e.x,e.y,
                                (float)Math.cos(a)*velocity,(float)Math.sin(a)*velocity,
                                10f+bossPhase*2f));
                    }
                    e.bossBurstPending=false;e.lastAttack=now;e.attackUntil=now+320;
                    burst(e.x,e.y,22,0xffffbd69);
                }
            }
            float moveFactor=(e.type==1&&now<e.lungeUntil)?2.15f:
                    (e.type==4?(bossPhase==2?1.65f:bossPhase==1?1.3f:1f):1f);
            float stepX=dirX*e.speed*moveFactor*dt,stepY=dirY*e.speed*moveFactor*dt;
            float nextX=e.x+stepX,nextY=e.y+stepY;
            if(!worldBlocked(nextX,nextY,e.r*.55f)){e.x=nextX;e.y=nextY;}
            else if(!worldBlocked(nextX,e.y,e.r*.55f)){e.x=nextX;}
            else if(!worldBlocked(e.x,nextY,e.r*.55f)){e.y=nextY;}
            e.phase+=dt*4;
            if(d<e.r+32&&now-lastDamage>620){
                int damage=e.type==4?20:e.type==2?16:e.type==3?9:e.type==1?7:6;
                if(selectedHero==1)damage=Math.max(1,Math.round(damage*(now < shieldUntil ? 0.28f : 0.75f)));
                hp=Math.max(0,hp-damage);lastDamage=now;damageFlash=now+160;
                e.attackUntil=now+690;
                burst(px,py,8,0xffff6858);sound(6);
                if(hp<=0)finishRun();
            }
        }
    }

    private void updateEnemyShots(float dt){
        for(Iterator<EnemyProjectile> it=enemyShots.iterator();it.hasNext();){
            EnemyProjectile shot=it.next();
            shot.x+=shot.vx*dt;shot.y+=shot.vy*dt;shot.life-=dt;
            if(dist(px,py,shot.x,shot.y)<20){
                long now=SystemClock.uptimeMillis();
                float received=shot.damage*(selectedHero==1?(now < shieldUntil ? 0.28f : 0.75f):1f);
                hp=Math.max(0,hp-received);damageFlash=now+150;
                burst(px,py,7,0xff9ce867);sound(6);
                it.remove();
                if(hp<=0)finishRun();
            }else if(shot.life<=0||shot.x<0||shot.x>WORLD_W||shot.y<0||shot.y>WORLD_H){
                it.remove();
            }
        }
    }

    private void updatePickups(float dt){
        for(Iterator<Pickup> it=pickups.iterator();it.hasNext();){
            Pickup d=it.next();d.life-=dt;
            if(dist(px,py,d.x,d.y)<34){
                if(d.type==0){hp=Math.min(100,hp+25);showToast("MED KIT +25");}
                else if(d.type==1){ammo=WEAPON_MAG[weaponType];weaponAmmo[weaponType]=ammo;reloading=false;showToast("AMMO REFILL");}
                else{damageBoostUntil=SystemClock.uptimeMillis()+6500;showToast("DAMAGE BOOST • 6.5 SEC");}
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
        c.save();
        c.translate(-cameraX,-cameraY);
        for(Particle a:particles){
            p.setColor(a.color);p.setAlpha((int)(255*Math.max(0,a.life/a.max)));
            c.drawCircle(a.x,a.y,a.size,p);
        }
        p.setAlpha(255);
        for(Pickup d:pickups){
            int col=d.type==0?0xff80c7ad:d.type==1?GOLD:0xffc48dff;
            circle(c,d.x,d.y,13,col);
            text(c,d.type==0?"+":d.type==1?"A":"D",d.x,d.y+5,14,0xff142126,true);
        }
        for(Bullet b:bullets){
            p.setColor(0x99ffbd69);p.setStrokeWidth(3);
            c.drawLine(b.x-b.vx*.035f,b.y-b.vy*.035f,b.x,b.y,p);
            circle(c,b.x,b.y,4,GOLD);circle(c,b.x,b.y,2,Color.WHITE);
        }
        for(EnemyProjectile shot:enemyShots){
            p.setColor(0x889ce867);p.setStrokeWidth(8);
            c.drawLine(shot.x-shot.vx*.045f,shot.y-shot.vy*.045f,shot.x,shot.y,p);
            circle(c,shot.x,shot.y,7,0xffa8ee63);circle(c,shot.x,shot.y,3,0xffedffc9);
        }
        for(Enemy e:enemies)drawEnemy(c,e);
        drawPlayerSprite(c);
        if(SystemClock.uptimeMillis()<damageBoostUntil){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xaada9cf0);
            c.drawCircle(px,py,52,p);p.setStyle(Paint.Style.FILL);
        }
        if(selectedHero==1&&SystemClock.uptimeMillis()<shieldUntil){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xaa8bd7e8);
            c.drawCircle(px,py,43,p);p.setStyle(Paint.Style.FILL);
        }
        if(manualAim){
            float ax=px+aimX*118f,ay=py+aimY*118f;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xbff4c77b);
            c.drawCircle(ax,ay,9,p);c.drawLine(ax-14,ay,ax+14,ay,p);c.drawLine(ax,ay-14,ax,ay+14,p);
            p.setStyle(Paint.Style.FILL);
        }
        c.restore();
        drawControls(c);
        if(SystemClock.uptimeMillis()<damageFlash){p.setColor(0x44ff382f);c.drawRect(0,0,W,H,p);}
    }

    private void drawEnemy(Canvas c,Enemy e){
        long now=SystemClock.uptimeMillis();
        float angle=(float)Math.toDegrees(Math.atan2(py-e.y,px-e.x));
        boolean attacking=now<e.attackUntil;
        if(sprites!=null)sprites.drawZombie(c,e.x,e.y,attacking,e.type,angle,now);
        if(e.type!=0){
            float width=e.type==4?104:e.type==2?88:e.type==3?64:52;
            float top=e.y-(e.type==4?82:e.type==2?68:e.type==3?58:48);
            box(c,e.x-width/2,top,width,5,0xff27332e,0xff27332e);
            box(c,e.x-width/2,top,width*Math.max(0,e.hp/e.maxHp),5,
                    e.type==2?0xffff8b55:ACID,e.type==2?0xffff8b55:ACID);
        }
        if(e.type==4&&e.bossBurstPending){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0x99ffc16c);
            float pulse=56+(float)Math.sin(now*.012f)*7;
            c.drawCircle(e.x,e.y,pulse,p);p.setStyle(Paint.Style.FILL);
        }
        if(e.type!=0){
            String enemyName=e.type==4?"WARDEN • P"+(e.hp/e.maxHp<.28f?3:e.hp/e.maxHp<.62f?2:1):
                    e.type==3?"SPITTER":e.type==2?"BRUTE":"RUNNER";
            text(c,enemyName,e.x,e.y-(e.type==4?90:58),9,
                    e.type==3?0xffa9ed72:e.type==2?0xffffa37d:0xffd2e7a0,true);
        }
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
        text(c,WEAPON_NAMES[weaponType]+" "+(reloading?"...":ammo+"/"+WEAPON_MAG[weaponType]),535,38,13,GOLD,true);
        text(c,"BEST "+best,685,38,14,0xffb9c99f,true);
        box(c,775,25,126,11,0xff35433c,0xff35433c);
        box(c,775,25,126*hp/100f,11,hp>35?ACID:0xffff715e,hp>35?ACID:0xffff715e);
        box(c,908,14,26,26,PANEL2,0xff81968a);text(c,paused?"▶":"Ⅱ",921,33,13,TEXT,true);
        drawMiniMap(c);
        if(combo>=3)text(c,"STREAK  x"+combo,480,76,16,GOLD,true);
        if(bossSpawned)text(c,"ELITE MUTANT • DEFEAT IT TO CLEAR THE SHIFT",480,98,12,0xffffa66f,true);
        if(toast.length()>0&&SystemClock.uptimeMillis()<toastUntil){
            box(c,355,112,250,34,0xee1d3029,ACID);text(c,toast,480,135,13,TEXT,true);
        }
    }

    private void drawMiniMap(Canvas c){
        box(c,835,64,110,78,0xdd101b20,0xff4b6255);
        p.setColor(0xff283b39);c.drawRect(843,72,937,134,p);
        p.setColor(0xff53695b);p.setStrokeWidth(1.5f);
        c.drawLine(890,72,890,134,p);c.drawLine(843,103,937,103,p);
        p.setStyle(Paint.Style.STROKE);p.setColor(0xff627a68);
        c.drawRect(843,72,937,134,p);p.setStyle(Paint.Style.FILL);
        for(Enemy e:enemies){
            float ex=846+e.x/WORLD_W*88f,ey=75+e.y/WORLD_H*56f;
            circle(c,ex,ey,e.type==4?3.8f:2.1f,e.type==4?GOLD:e.type==3?0xffa9ed72:0xffde8a72);
        }
        float playerX=846+px/WORLD_W*88f,playerY=75+py/WORLD_H*56f;
        circle(c,playerX,playerY,4.2f,ACID);
        p.setColor(0x99c7e36b);p.setStrokeWidth(1.5f);
        c.drawCircle(playerX,playerY,7,p);
    }

    private void drawPause(Canvas c){
        p.setColor(0xc9081014);c.drawRect(0,0,W,H,p);
        text(c,"SHIFT PAUSED",480,220,42,TEXT,true);
        text(c,"TAKE A BREATH. THE NIGHT IS WAITING.",480,258,15,0xffa8b9a7,false);
        box(c,350,300,260,60,0xff304936,ACID);text(c,"RESUME",480,338,21,TEXT,true);
        box(c,350,374,260,48,PANEL2,0xff718a7c);text(c,"RESTART RUN",480,405,16,TEXT,true);
        box(c,350,436,260,44,PANEL2,0xff718a7c);text(c,"MAIN MENU",480,465,15,TEXT,true);
    }

    private void saveRunRecord(){
        if(!saved){
            if(score>best){best=score;prefs.edit().putInt("best_score",best).apply();}
            saved=true;
        }
    }

    private void finishRun(){
        dead=true;victory=false;fireHeld=false;mx=my=0;aimId=-1;
        saveRunRecord();
        sound(7);
    }

    private void finishVictory(){
        dead=true;victory=true;fireHeld=false;mx=my=0;aimId=-1;
        saveRunRecord();
        showToast("GREYLINE CONTAINMENT RESTORED");
        sound(5);
    }
    private void drawGameOver(Canvas c){
        p.setColor(0xd9080d12);c.drawRect(0,0,W,H,p);
        text(c,victory?"CONTAINMENT SECURED":"SHIFT OVER",480,190,victory?34:44,victory?ACID:0xffffbd69,true);
        text(c,victory?"FIVE SHIFTS SURVIVED. GREYLINE IS SAFE.":"YOU HELD THE LINE.",480,220,15,0xffb8c8b6,true);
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

    private void box(Canvas c,float x,float y,float w,float h,int fill,int stroke){
        p.setStyle(Paint.Style.FILL);p.setColor(fill);c.drawRoundRect(x,y,x+w,y+h,10,10,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(stroke);c.drawRoundRect(x,y,x+w,y+h,10,10,p);p.setStyle(Paint.Style.FILL);
    }
    private void circle(Canvas c,float x,float y,float r,int color){p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawCircle(x,y,r,p);}
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){
        p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,p);
    }
    private boolean worldBlocked(float x,float y,float radius){
        // The depot layout repeats in four sectors of the connected 2x2 map.
        float lx=x%960f,ly=y%540f;
        if(inside(lx,ly,96-radius,166-radius,172+radius,230+radius))return true;
        if(inside(lx,ly,151-radius,188-radius,212+radius,246+radius))return true;
        if(inside(lx,ly,735-radius,138-radius,814+radius,211+radius))return true;
        if(inside(lx,ly,795-radius,184-radius,856+radius,246+radius))return true;
        if(inside(lx,ly,245-radius,423-radius,333+radius,480+radius))return true;
        if(inside(lx,ly,629-radius,409-radius,708+radius,475+radius))return true;
        if(dist(lx,ly,332,170)<19+radius||dist(lx,ly,365,178)<19+radius||
           dist(lx,ly,690,352)<19+radius||dist(lx,ly,724,362)<19+radius)return true;
        return false;
    }

    private boolean inside(float x,float y,float left,float top,float right,float bottom){
        return x>=left&&x<=right&&y>=top&&y<=bottom;
    }

    private float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    private float dist(float x1,float y1,float x2,float y2){return (float)Math.hypot(x1-x2,y1-y2);}

    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked(),index=e.getActionIndex();
        float x=(e.getX(index)-viewOffsetX)/Math.max(.001f,viewScale),y=(e.getY(index)-viewOffsetY)/Math.max(.001f,viewScale);
        if(!started){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>280&&y<390){
                    int pick=(int)((x-183)/205);
                    if(pick>=0&&pick<3)selectedHero=pick;
                }else if(y>390&&y<455&&x>300&&x<660){
                    startRun();
                }
                invalidate();return true;
            }
            return true;
        }
        if(paused){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>285&&y<365&&x>320&&x<640){paused=false;lastFrame=SystemClock.uptimeMillis();}
                else if(y>370&&y<435&&x>320&&x<640){resetRun();startRun();}
                else if(y>435&&y<490&&x>320&&x<640){started=false;paused=false;resetRun();}
            }
            return true;
        }
        if(dead){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>315&&y<390&&x>320&&x<640){resetRun();startRun();}
                else if(y>395&&y<455&&x>320&&x<640){started=false;dead=false;}
            }
            return true;
        }
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            int id=e.getPointerId(index);
            if(y<52&&x>890){paused=true;fireHeld=false;mx=my=0;return true;}
            if(y<52&&x>465&&x<620){cycleWeapon();return true;}
            if(x<245&&y>365){joyId=id;setJoystick(e,index);}
            else if(x>745&&y>395){fireId=id;fireHeld=true;}
            else if(x>590&&x<730&&y>420){
                long now=SystemClock.uptimeMillis();
                long cooldown=selectedHero==0?1700:selectedHero==1?2400:2200;
                if(now-lastDash>cooldown){
                    dashUntil=now+(selectedHero==1?190:260);lastDash=now;
                    burst(px,py,9,selectedHero==2?0xff80c7ad:ACID);
                    if(selectedHero==1){shieldUntil=now+900;showToast("BRACE • DAMAGE REDUCED");}
                    else if(selectedHero==2){hp=Math.min(100,hp+15);showToast("FIELD PULSE +15");}
                    else showToast("QUICKSTEP");
                    sound(3);
                }
            }else if(x>450&&x<585&&y>420){beginReload();}
            else if(x>390&&y<390){aimId=id;setAim(x,y);}
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE){
            if(joyId!=-1){int j=e.findPointerIndex(joyId);if(j>=0)setJoystick(e,j);}
            if(aimId!=-1){int a=e.findPointerIndex(aimId);if(a>=0){float ax=(e.getX(a)-viewOffsetX)/Math.max(.001f,viewScale),ay=(e.getY(a)-viewOffsetY)/Math.max(.001f,viewScale);setAim(ax,ay);}}
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            if(action==MotionEvent.ACTION_CANCEL){joyId=fireId=aimId=-1;mx=my=0;fireHeld=false;return true;}
            int id=e.getPointerId(index);
            if(id==joyId){joyId=-1;mx=my=0;}
            if(id==fireId){fireId=-1;fireHeld=false;}
            if(id==aimId){aimId=-1;}
            return true;
        }
        return true;
    }

    private void cycleWeapon(){
        weaponAmmo[weaponType]=ammo;
        weaponType=(weaponType+1)%WEAPON_NAMES.length;
        ammo=weaponAmmo[weaponType];
        reloading=false;
        showToast("WEAPON • "+WEAPON_NAMES[weaponType]);
        sound(4);
    }

    private void setAim(float x,float y){
        // Touch coordinates are viewport-relative; convert them into world space before aiming.
        float dx=(x+cameraX)-px,dy=(y+cameraY)-py,d=(float)Math.hypot(dx,dy);
        if(d>12f){aimX=dx/d;aimY=dy/d;manualAim=true;}
    }

    private void setJoystick(MotionEvent e,int index){
        float x=(e.getX(index)-viewOffsetX)/Math.max(.001f,viewScale),y=(e.getY(index)-viewOffsetY)/Math.max(.001f,viewScale);
        mx=clamp((x-112)/62f,-1,1);my=clamp((y-455)/62f,-1,1);
        float d=(float)Math.hypot(mx,my);if(d>1){mx/=d;my/=d;}
    }
    public boolean handleBackPressed(){
        if(!started)return false;
        if(dead){started=false;dead=false;}
        else paused=!paused;
        fireHeld=false;aimId=-1;mx=my=0;lastFrame=SystemClock.uptimeMillis();invalidate();
        return true;
    }

    private void resetRun(){
        enemies.clear();bullets.clear();enemyShots.clear();particles.clear();pickups.clear();
        px=WORLD_W/2f;py=WORLD_H/2f;cameraX=px-W/2f;cameraY=py-H/2f;hp=100;weaponType=0;for(int i=0;i<weaponAmmo.length;i++)weaponAmmo[i]=WEAPON_MAG[i];ammo=weaponAmmo[0];kills=score=0;wave=1;combo=comboBest=waveKills=0;
        bossSpawned=false;dead=paused=false;victory=false;saved=false;reloading=false;fireHeld=false;
        joyId=fireId=aimId=-1;mx=my=0;manualAim=false;aimX=1f;aimY=0f;shieldUntil=damageBoostUntil=0;
    }
    @Override protected void onDetachedFromWindow(){
        super.onDetachedFromWindow();if(tones!=null)tones.release();setKeepScreenOn(false);
    }
}
