package com.oddzombies.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class ZombieGameView extends View {
    private static final int W = 960, H = 540;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final ArrayList<Enemy> enemies = new ArrayList<>();
    private final ArrayList<Bullet> bullets = new ArrayList<>();

    private static final String[] HEROES = {"SCOUT", "BRUISER", "MEDIC"};
    private static final int[] HERO_COLORS = {0xffe9b96e, 0xffcf8064, 0xff83c5b5};
    private int hero = 0;
    private float playerX = 480, playerY = 280;
    private float moveX, moveY;
    private boolean firing, started, dead, choosingHero = true;
    private int hp = 100, kills, wave = 1, score, ammo = 12;
    private int bestScore;
    private boolean savedRun;
    private int joystickPointer = -1, firePointer = -1;
    private long lastMedicRegen;
    private long lastFrame = System.currentTimeMillis();
    private long lastDamage, lastShot, lastSpawn;
    private long dashUntil, lastDash;
    private float hitFlash;
    private final LocalMultiplayer multiplayer;
    private volatile String networkStatus = "LOCAL MULTIPLAYER • BETA";
    private volatile float remotePlayerX = -100, remotePlayerY = -100;
    private volatile int remotePlayerHp = 100;
    private volatile boolean remotePlayerVisible;
    private boolean networkMode;

    private static class Enemy {
        float x, y, radius, speed, hp, maxHp;
        int type;
        Enemy(float x, float y, int type, int wave) {
            this.x=x; this.y=y; this.type=type;
            radius = type == 2 ? 27 : (type == 1 ? 19 : 15);
            speed = (type == 2 ? 24 : type == 1 ? 43 : 55) + wave * 1.8f;
            maxHp = hp = (type == 2 ? 8 : type == 1 ? 3 : 2) + wave * .45f;
        }
    }
    private static class Bullet {
        float x,y,vx,vy,life=1.25f;
        Bullet(float x,float y,float vx,float vy){this.x=x;this.y=y;this.vx=vx;this.vy=vy;}
    }

    public ZombieGameView(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setFocusable(true);
        bestScore = context.getSharedPreferences("odd_zombies", Context.MODE_PRIVATE).getInt("best_score", 0);
        multiplayer = new LocalMultiplayer(new LocalMultiplayer.Listener(){
            @Override public void onStatus(String status){networkStatus=status;if(status.startsWith("CONNECTED")){networkMode=true;if(!started){started=true;lastFrame=System.currentTimeMillis();lastSpawn=lastFrame;}}invalidate();}
            @Override public void onRemotePlayer(float x,float y,int remoteHp,boolean visible){remotePlayerX=x;remotePlayerY=y;remotePlayerHp=remoteHp;remotePlayerVisible=visible;invalidate();}
        });
    }

    @Override protected void onDraw(Canvas raw) {
        super.onDraw(raw);
        float sx=getWidth()/(float)W, sy=getHeight()/(float)H;
        raw.save(); raw.scale(sx,sy);
        drawWorld(raw);
        if (!started) drawMenu(raw);
        else {
            if (!dead) update();
            drawActors(raw);
            drawHud(raw);
            if (dead) drawGameOver(raw);
        }
        raw.restore();
        postInvalidateDelayed(16);
    }

    private void drawWorld(Canvas c) {
        c.drawColor(0xff080f14);
        paint.setColor(0xff17282b); paint.setStrokeWidth(1);
        for(int x=0;x<W;x+=48)c.drawLine(x,0,x,H,paint);
        for(int y=0;y<H;y+=48)c.drawLine(0,y,W,y,paint);
        paint.setColor(0x332d4840);
        for(int i=0;i<18;i++){
            float x=(i*173+37)%W, y=(i*91+53)%H;
            c.drawCircle(x,y,2+(i%3),paint);
        }
        paint.setColor(0xff20302e); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3);
        c.drawRoundRect(12,58,948,526,18,18,paint); paint.setStyle(Paint.Style.FILL);
    }

    private void drawMenu(Canvas c) {
        text(c,"ODD ZOMBIES",480,128,54,0xffe5e8d5,true);
        text(c,"THE NIGHT SHIFT",480,169,19,0xffa8c66c,true);
        text(c,"CHOOSE YOUR SURVIVOR",480,235,18,0xffc4cbb9,true);
        for(int i=0;i<3;i++){
            float x=190+i*205;
            box(c,x,270,175,112,i==hero?0xff34483b:0xff1b292b,i==hero?0xffbce36f:0xff53645a);
            circle(c,x+87,306,19,HERO_COLORS[i]);
            text(c,HEROES[i],x+87,350,18,0xffedf0df,true);
            text(c,i==0?"FAST":i==1?"TOUGH":"BALANCED",x+87,370,11,0xffaeb9a5,false);
        }
        box(c,350,397,260,54,0xff354a38,0xffbce36f);
        text(c,"START OFFLINE",480,432,21,0xffe9f1dc,true);
        box(c,205,466,240,48,0xff273d3b,0xff7d9a86);
        text(c,"HOST HOTSPOT",325,497,17,0xffd9e4d1,true);
        box(c,515,466,240,48,0xff273d3b,0xff7d9a86);
        text(c,"JOIN GAME",635,497,17,0xffd9e4d1,true);
        text(c,"BEST SCORE  "+bestScore,480,385,14,0xffe9c77f,true);
        text(c,networkStatus,480,532,11,0xffa8c66c,false);
    }

    private void update() {
        long now=System.currentTimeMillis();
        float dt=Math.min(.04f,Math.max(.001f,(now-lastFrame)/1000f));
        lastFrame=now;
        float speed=hero==0?255:hero==1?190:220;
        if(now<dashUntil)speed*=2.3f;
        playerX=clamp(playerX+moveX*speed*dt,28,932);
        playerY=clamp(playerY+moveY*speed*dt,78,505);
        multiplayer.updateLocal(playerX,playerY,hp);

        if(hero==2 && now-lastMedicRegen>8000 && hp<100){hp=Math.min(100,hp+3);lastMedicRegen=now;}
        if(now-lastSpawn>Math.max(330,1250-wave*55)){
            spawnEnemy(); lastSpawn=now;
        }
        if(firing && now-lastShot>(hero==0?210:hero==1?330:270)){
            if(ammo>0){shoot();ammo--;lastShot=now;}
            else if(now-lastShot>850){ammo=12;lastShot=now;}
        }
        if(ammo==0 && now-lastShot>850)ammo=12;

        for(Iterator<Bullet> it=bullets.iterator();it.hasNext();){
            Bullet b=it.next(); b.x+=b.vx*dt;b.y+=b.vy*dt;b.life-=dt;
            boolean hit=false;
            for(Iterator<Enemy> ei=enemies.iterator();ei.hasNext();){
                Enemy e=ei.next();
                if(distance(b.x,b.y,e.x,e.y)<e.radius+5){
                    e.hp-=hero==1?2.2f:1.25f;hit=true;
                    if(e.hp<=0){ei.remove();kills++;score+=e.type==2?100:e.type==1?35:15;if(kills%10==0)wave++;if(kills%6==0)hp=Math.min(100,hp+4);}
                    break;
                }
            }
            if(hit||b.life<=0||b.x<0||b.x>W||b.y<0||b.y>H)it.remove();
        }

        for(Enemy e:enemies){
            float dx=playerX-e.x,dy=playerY-e.y,d=Math.max(1,(float)Math.hypot(dx,dy));
            e.x+=dx/d*e.speed*dt;e.y+=dy/d*e.speed*dt;
            if(d<e.radius+17 && now-lastDamage>650){
                hp-=e.type==2?13:e.type==1?8:5;
                lastDamage=now;hitFlash=.18f;
                if(hp<=0){hp=0;dead=true;}
            }
        }
        if(hitFlash>0)hitFlash-=dt;
    }

    private void spawnEnemy(){
        int side=random.nextInt(4); float x=side==0?25:side==1?935:random.nextInt(W);
        float y=side==2?75:side==3?510:78+random.nextInt(425);
        int type=(wave%5==0 && kills>0 && kills%10<2)?2:(random.nextFloat()<Math.min(.35f,wave*.035f)?1:0);
        enemies.add(new Enemy(x,y,type,wave));
        if(enemies.size()>45)enemies.remove(0);
    }

    private void shoot(){
        Enemy target=null;float best=Float.MAX_VALUE;
        for(Enemy e:enemies){float d=distance(playerX,playerY,e.x,e.y);if(d<best){best=d;target=e;}}
        float dx=target==null?1:target.x-playerX,dy=target==null?0:target.y-playerY;
        float d=Math.max(1,(float)Math.hypot(dx,dy));
        bullets.add(new Bullet(playerX,playerY,dx/d*510,dy/d*510));
    }

    private void drawActors(Canvas c){
        for(Bullet b:bullets){circle(c,b.x,b.y,5,0xffffd77a);circle(c,b.x,b.y,2,0xffffffff);}
        for(Enemy e:enemies){
            int body=e.type==2?0xff75504a:e.type==1?0xff657d48:0xff4f7654;
            circle(c,e.x,e.y,e.radius,body);
            circle(c,e.x-6,e.y-4,3,0xffd6e77e);circle(c,e.x+6,e.y-4,3,0xffd6e77e);
            box(c,e.x-8,e.y+6,16,4,0xff1a2920,0xff1a2920);
            if(e.type==2||e.type==1){
                box(c,e.x-e.radius,e.y-e.radius-9,e.radius*2,4,0xff26302b,0xff26302b);
                box(c,e.x-e.radius,e.y-e.radius-9,e.radius*2*(e.hp/e.maxHp),4,0xffd66d56,0xffd66d56);
            }
        }
        circle(c,playerX,playerY,18,HERO_COLORS[hero]);
        circle(c,playerX-6,playerY-4,3,0xff152026);circle(c,playerX+6,playerY-4,3,0xff152026);
        if(remotePlayerVisible){circle(c,remotePlayerX,remotePlayerY,20,0xff78bce0);circle(c,remotePlayerX-6,remotePlayerY-4,3,0xff14202b);circle(c,remotePlayerX+6,remotePlayerY-4,3,0xff14202b);text(c,"ALLY",remotePlayerX,remotePlayerY-29,11,0xffa9dfff,true);}
        if(hitFlash>0){paint.setColor(0x55ff4038);c.drawRect(0,0,W,H,paint);}
        drawControls(c);
    }

    private void drawControls(Canvas c){
        circle(c,112,455,64,0x553b5550);circle(c,112,455,39,0x664d6960);
        circle(c,112+moveX*25,455+moveY*25,17,0xffb9cb9b);
        box(c,770,416,150,90,0xff314b3d,0xffbce36f);text(c,"FIRE",845,471,25,0xffedf2df,true);
        box(c,600,438,115,60,0xff273a3c,0xff7d9a86);text(c,"DASH",657,476,18,0xffd9e4d1,true);
    }

    private void drawHud(Canvas c){
        box(c,20,12,920,39,0xff142126,0xff344b45);
        text(c,"WAVE "+wave,100,39,18,0xffdce6d3,true);
        text(c,"KILLS "+kills,265,39,18,0xffdce6d3,true);
        text(c,"SCORE "+score,430,39,18,0xffdce6d3,true);
        text(c,"AMMO "+ammo,575,39,18,0xffe9c77f,true);
        text(c,"BEST "+bestScore,700,39,15,0xffb9c99f,true);
        box(c,755,24,150,12,0xff39423b,0xff39423b);
        box(c,755,24,150*hp/100f,12,0xffb6d36e,0xffb6d36e);
    }

    private void drawGameOver(Canvas c){
        if(!savedRun){
            if(score>bestScore){bestScore=score;getContext().getSharedPreferences("odd_zombies",Context.MODE_PRIVATE).edit().putInt("best_score",bestScore).apply();}
            savedRun=true;
        }
        paint.setColor(0xc9080d12);c.drawRect(0,0,W,H,paint);
        text(c,"OVERRUN",480,220,48,0xffe6b46c,true);
        text(c,"KILLS  "+kills+"     SCORE  "+score,480,266,21,0xffe6e8d8,true);
        box(c,350,300,260,70,0xff354a38,0xffbce36f);
        text(c,"PLAY AGAIN",480,345,22,0xffedf2df,true);
    }

    private void box(Canvas c,float x,float y,float w,float h,int fill,int stroke){
        paint.setColor(fill);paint.setStyle(Paint.Style.FILL);c.drawRoundRect(x,y,x+w,y+h,12,12,paint);
        paint.setColor(stroke);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);c.drawRoundRect(x,y,x+w,y+h,12,12,paint);paint.setStyle(Paint.Style.FILL);
    }
    private void circle(Canvas c,float x,float y,float r,int color){paint.setColor(color);paint.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r,paint);}
    private void text(Canvas c,String s,float x,float y,float size,int color,boolean bold){
        paint.setColor(color);paint.setTextSize(size);paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.create("sans-serif-condensed",bold?Typeface.BOLD:Typeface.NORMAL));c.drawText(s,x,y,paint);
    }
    private float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
    private float distance(float x1,float y1,float x2,float y2){return (float)Math.hypot(x1-x2,y1-y2);}

    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        int index=e.getActionIndex();
        float x=e.getX(index)*W/getWidth(), y=e.getY(index)*H/getHeight();
        if(!started){
            if(action==MotionEvent.ACTION_DOWN){
                if(y>250&&y<400){int pick=(int)((x-190)/205);if(pick>=0&&pick<3)hero=pick;}
                if(y>390&&y<455&&x>300&&x<660){networkMode=false;started=true;lastFrame=System.currentTimeMillis();lastSpawn=lastFrame;}
                if(y>460&&x>190&&x<460){networkStatus="STARTING HOTSPOT HOST…";multiplayer.startHost();networkMode=true;started=true;lastFrame=System.currentTimeMillis();lastSpawn=lastFrame;}
                if(y>460&&x>500&&x<770){networkStatus="SEARCHING FOR HOST…";multiplayer.discoverAndJoin();}
                invalidate();return true;
            }
            return true;
        }
        if(dead){
            if(action==MotionEvent.ACTION_DOWN&&y>285&&y<390&&x>300&&x<660)resetGame();
            return true;
        }
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
            int id=e.getPointerId(index);
            if(x<245&&y>365){
                joystickPointer=id;
                updateJoystick(e,index);
            }else if(x>745&&y>395){
                firePointer=id; firing=true;
            }else if(x>575&&x<730&&y>420&&System.currentTimeMillis()-lastDash>1800){
                dashUntil=System.currentTimeMillis()+220;lastDash=System.currentTimeMillis();
            }
            return true;
        }
        if(action==MotionEvent.ACTION_MOVE){
            if(joystickPointer!=-1){
                int p=e.findPointerIndex(joystickPointer);
                if(p>=0)updateJoystick(e,p);
            }
            return true;
        }
        if(action==MotionEvent.ACTION_POINTER_UP||action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL){
            if(action==MotionEvent.ACTION_CANCEL){
                joystickPointer=firePointer=-1;moveX=moveY=0;firing=false;return true;
            }
            int id=e.getPointerId(index);
            if(id==joystickPointer){joystickPointer=-1;moveX=moveY=0;}
            if(id==firePointer){firePointer=-1;firing=false;}
            return true;
        }
        return true;
    }

    private void updateJoystick(MotionEvent e,int pointer){
        float x=e.getX(pointer)*W/getWidth(), y=e.getY(pointer)*H/getHeight();
        moveX=clamp((x-112)/62f,-1,1);moveY=clamp((y-455)/62f,-1,1);
        float d=(float)Math.hypot(moveX,moveY);if(d>1){moveX/=d;moveY/=d;}
    }

    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();multiplayer.close();}

    private void resetGame(){
        enemies.clear();bullets.clear();playerX=480;playerY=280;hp=100;kills=0;score=0;wave=1;ammo=12;remotePlayerVisible=false;
        dead=false;savedRun=false;firing=false;joystickPointer=firePointer=-1;moveX=moveY=0;lastMedicRegen=System.currentTimeMillis();lastFrame=System.currentTimeMillis();lastSpawn=lastFrame;
    }
}
