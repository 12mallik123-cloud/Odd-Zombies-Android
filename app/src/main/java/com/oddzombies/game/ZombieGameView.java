package com.oddzombies.game;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;
public class ZombieGameView extends View {
 private final Paint p=new Paint(3); private final Random rng=new Random();
 private final ArrayList<float[]> zombies=new ArrayList<>(); private float px=480,py=270,joyX,joyY; private boolean fire; private long last=System.currentTimeMillis(); private int wave=1,kills=0,hp=100; private boolean started=false,dead=false;
 public ZombieGameView(Context c){super(c); setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
 private void color(Canvas c,int col){p.setColor(col);p.setStyle(Paint.Style.FILL);}
 protected void onDraw(Canvas raw){super.onDraw(raw); float sx=getWidth()/960f,sy=getHeight()/540f; raw.save();raw.scale(sx,sy); Canvas c=raw;
 c.drawColor(Color.rgb(7,13,19));
 p.setColor(Color.rgb(20,35,37));p.setStrokeWidth(1);for(int x=0;x<960;x+=48)c.drawLine(x,0,x,540,p);for(int y=0;y<540;y+=48)c.drawLine(0,y,960,y,p);
 if(!started){center(c,"ODD ZOMBIES",150,48,0xffd9e6c0);center(c,"NIGHT SHIFT  /  SURVIVE THE ODD",205,19,0xff91b75d);button(c,350,275,260,70,"START SURVIVAL");center(c,"OFFLINE MODE  •  MOBILE SURVIVAL",410,15,0xffaab5a7);raw.restore();return;}
 if(!dead)update();
 for(float[] z:zombies){color(c,0xff4d6a50);c.drawCircle(z[0],z[1],z[2],p);color(c,0xffbce36f);c.drawCircle(z[0]-7,z[1]-4,3,p);c.drawCircle(z[0]+7,z[1]-4,3,p);color(c,0xff18251d);c.drawRect(z[0]-8,z[1]+6,z[0]+8,z[1]+10,p);}
 color(c,0xffe6b66c);c.drawCircle(px,py,17,p);color(c,0xff101820);c.drawCircle(px-6,py-3,3,p);c.drawCircle(px+6,py-3,3,p);
 center(c,"NIGHT "+wave+"     KILLS "+kills+"     HP "+hp,35,20,0xffe9e5d5);
 button(c,32,430,150,78,"MOVE");button(c,770,420,155,90,"FIRE");
 if(dead){color(c,0xbb05080d);c.drawRect(0,0,960,540,p);center(c,"YOU WERE OVERRUN",230,42,0xffe6b66c);button(c,350,285,260,65,"RESTART");}
 raw.restore(); postInvalidateDelayed(16);
 }
 private void update(){long now=System.currentTimeMillis();float dt=Math.min(.04f,(now-last)/1000f);last=now;
 px=Math.max(20,Math.min(940,px+joyX*220*dt));py=Math.max(70,Math.min(510,py+joyY*220*dt));
 if(rng.nextFloat()<dt*(.45f+wave*.12f)&&zombies.size()<55)zombies.add(new float[]{rng.nextBoolean()?(rng.nextBoolean()?0:960):rng.nextInt(960),rng.nextBoolean()?65:530,15+rng.nextInt(8),18+wave*2});
 for(Iterator<float[]> it=zombies.iterator();it.hasNext();){float[] z=it.next();float dx=px-z[0],dy=py-z[1],d=(float)Math.hypot(dx,dy);if(d>1){z[0]+=dx/d*(34+wave*2)*dt;z[1]+=dy/d*(34+wave*2)*dt;}if(d<27){hp-=1;if(hp<=0)dead=true;}if(fire&&d<240){it.remove();kills++;if(kills%12==0)wave++;break;}}
 }
 private void center(Canvas c,String s,float y,float size,int col){p.setColor(col);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);c.drawText(s,480,y,p);}
 private void button(Canvas c,float x,float y,float w,float h,String s){p.setColor(0xff263a36);c.drawRoundRect(x,y,x+w,y+h,16,16,p);p.setColor(0xffbce36f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(x,y,x+w,y+h,16,16,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(22);p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText(s,x+w/2,y+h/2+8,p);}
 public boolean onTouchEvent(android.view.MotionEvent e){float x=e.getX()*960/getWidth(),y=e.getY()*540/getHeight();int a=e.getActionMasked();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){if(!started){started=true;return true;}if(dead){if(x>300&&x<660&&y>250&&y<390){zombies.clear();wave=1;kills=0;hp=100;dead=false;}return true;}if(x<250&&y>380){joyX=(x-120)/120;joyY=(y-465)/85;float d=(float)Math.hypot(joyX,joyY);if(d>1){joyX/=d;joyY/=d;}}else if(x>700){fire=true;}return true;}if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){joyX=joyY=0;fire=false;return true;}return true;}
}
