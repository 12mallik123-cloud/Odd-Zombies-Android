package com.oddzombies.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

/** Loads and renders authored third-party 2D sprites and the depot tile set. */
final class SpriteBank {
    private static final String TAG = "OddZombiesSprites";
    private final Context context;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint detailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zombiePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private static final android.graphics.ColorFilter[] ZOMBIE_TINTS = {
        null,
        new PorterDuffColorFilter(0xffc9ef93,PorterDuff.Mode.MULTIPLY),
        new PorterDuffColorFilter(0xffb77a61,PorterDuff.Mode.MULTIPLY),
        new PorterDuffColorFilter(0xff9fe767,PorterDuff.Mode.MULTIPLY),
        new PorterDuffColorFilter(0xffffc37b,PorterDuff.Mode.MULTIPLY)
    };
    private final Bitmap characterAtlas;
    private final Bitmap[] zombieWalk = new Bitmap[17];
    private final Bitmap[] zombieAttack = new Bitmap[9];
    private final Bitmap[] floorTiles = new Bitmap[7];
    private final Bitmap[] propTiles = new Bitmap[6];
    private Bitmap mapCache;
    private final Rect mapSource = new Rect();
    private final RectF mapDestination = new RectF(0,0,960,540);
    private final Bitmap[] scoutWalk = new Bitmap[8];
    private final Bitmap[] scoutIdle = new Bitmap[8];
    private final Bitmap scoutGun;
    private final Bitmap scoutMachine;
    private static final String[] SCOUT_DIRS = {"down","downleft","left","upleft","up","upright","right","downright"};

    private static final int[][] HERO_RECTS = {
        // Scout: soldier1
        {353,132,389,175, 113,0,165,43, 110,132,162,175, 264,44,306,87},
        // Tank: manBrown
        {459,44,492,87, 262,176,311,219, 214,88,263,131, 312,176,351,219},
        // Medic: womanGreen
        {386,44,422,87, 58,44,110,87, 111,44,163,87, 266,0,308,43}
    };

    SpriteBank(Context context) {
        this.context = context.getApplicationContext();
        characterAtlas = load("graphics/kenney/kenney_topdown_characters.png");
        int[] floors = {10,405,407,409,411,413,415};
        for (int i=0;i<floors.length;i++) floorTiles[i] = load(tilePath(floors[i]));
        int[] props = {100,150,200,250,300,350};
        for (int i=0;i<props.length;i++) propTiles[i] = load(tilePath(props[i]));
        for (int i=0;i<zombieWalk.length;i++) {
            zombieWalk[i] = load(String.format(java.util.Locale.US,
                    "graphics/zombie/walk_%02d.png", i));
        }
        for (int i=0;i<zombieAttack.length;i++) {
            zombieAttack[i] = load(String.format(java.util.Locale.US,
                    "graphics/zombie/attack_%02d.png", i));
        }
        scoutGun = load("graphics/kenney/weapon_gun.png");
        scoutMachine = load("graphics/kenney/weapon_machine.png");
        for(int i=0;i<SCOUT_DIRS.length;i++){
            scoutWalk[i]=load("graphics/player/scout_walk_"+SCOUT_DIRS[i]+".png",2);
            scoutIdle[i]=load("graphics/player/scout_idle_"+SCOUT_DIRS[i]+".png",2);
        }
    }

    private String tilePath(int id) {
        return String.format(java.util.Locale.US, "graphics/kenney/tiles/tile_%02d.png", id);
    }

    private Bitmap load(String path) {
        return load(path,1);
    }

    private Bitmap load(String path,int sampleSize) {
        try (InputStream in = context.getAssets().open(path)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            options.inSampleSize = Math.max(1,sampleSize);
            Bitmap bitmap = BitmapFactory.decodeStream(in, null, options);
            if (bitmap == null) Log.e(TAG, "Could not decode " + path);
            return bitmap;
        } catch (IOException e) {
            Log.e(TAG, "Missing game asset: " + path, e);
            return null;
        }
    }

    boolean isReady() {
        return characterAtlas != null && zombieWalk[0] != null && floorTiles[0] != null;
    }

    void drawHero(Canvas canvas, float x, float y, int hero, int weaponType, int mode, float angleDegrees,
                  float scale, float timeSeconds) {
        if (characterAtlas == null) return;
        int h = Math.max(0, Math.min(2, hero));
        int state = Math.max(0, Math.min(3, mode));
        if(h==0){
            drawScout(canvas,x,y,weaponType,state,angleDegrees,scale,timeSeconds);
            return;
        }
        int[] r = HERO_RECTS[h];
        int offset = state * 4;
        Rect src = new Rect(r[offset],r[offset+1],r[offset+2],r[offset+3]);
        float bob = state == 1 ? (float)Math.sin(timeSeconds * 13f) * 2.2f : 0f;
        float w = 68f * scale;
        float height = 74f * scale;
        RectF dst = new RectF(x-w/2f, y-height/2f+bob, x+w/2f, y+height/2f+bob);
        canvas.save();
        canvas.rotate(angleDegrees, x, y);
        canvas.drawBitmap(characterAtlas, src, dst, paint);
        canvas.restore();
    }

    private void drawScout(Canvas canvas,float x,float y,int weaponType,int mode,float angle,float scale,float timeSeconds) {
        int dir=directionIndex(angle);
        boolean moving=mode==1;
        Bitmap sheet=moving?scoutWalk[dir]:scoutIdle[dir];
        if(sheet==null)sheet=firstAvailable(moving?scoutWalk:scoutIdle);
        if(sheet==null)return;
        int frameCount=moving?9:14;
        int frame=(int)((timeSeconds*(moving?12f:8f))%frameCount);
        int cell=128;
        Rect src=new Rect((frame%4)*cell,(frame/4)*cell,(frame%4+1)*cell,(frame/4+1)*cell);
        float bob=moving?0f:(float)Math.sin(timeSeconds*3.8f)*.7f;
        float w=128f*scale,h=128f*scale;
        // The source pack's measured foot pivot is (128,166) in its 256px cell.
        float pivotY=83f*scale;
        RectF dst=new RectF(x-w/2f,y-pivotY+bob,x+w/2f,y-pivotY+h+bob);
        canvas.drawBitmap(sheet,src,dst,paint);

        // Add the small CC0 top-down pistol as a separate hand-held layer.
        Bitmap gun=weaponType==0?scoutGun:scoutMachine;
        if(gun!=null){
            double rad=Math.toRadians(angle);
            float localX=23f*scale,localY=-6f*scale;
            float gx=x+(float)(localX*Math.cos(rad)-localY*Math.sin(rad));
            float gy=y-pivotY*.34f+(float)(localX*Math.sin(rad)+localY*Math.cos(rad));
            canvas.save();
            canvas.rotate(angle,gx,gy);
            float gunScale=weaponType==2?1.38f:weaponType==3?1.24f:1f;
            canvas.drawBitmap(gun,null,
                    new RectF(gx-17f*scale*gunScale,gy-6f*scale*gunScale,gx+17f*scale*gunScale,gy+6f*scale*gunScale),paint);
            canvas.restore();
        }
    }

    private int directionIndex(float angle) {
        float a=(angle%360f+360f)%360f;
        if(a<22.5f||a>=337.5f)return 6; // East
        if(a<67.5f)return 7;            // SouthEast
        if(a<112.5f)return 0;           // South
        if(a<157.5f)return 1;           // SouthWest
        if(a<202.5f)return 2;           // West
        if(a<247.5f)return 3;           // NorthWest
        if(a<292.5f)return 4;           // North
        return 5;                       // NorthEast
    }

    void drawZombie(Canvas canvas, float x, float y, boolean attacking, int type,
                    float angleDegrees, long now,float opacity) {
        Bitmap[] frames = attacking ? zombieAttack : zombieWalk;
        int t=Math.max(0,Math.min(4,type));
        int fps = attacking ? 13 : (t==1?14:10);
        int index = (int)((now / (1000 / fps)) % frames.length);
        Bitmap frame = frames[index];
        if (frame == null) frame = firstAvailable(frames);
        if (frame == null) return;
        float shrink=.55f+.45f*Math.max(0f,Math.min(1f,opacity));
        float w = (t==4?112f:t==2?94f:t==3?82f:t==1?68f:78f)*shrink;
        float h = (t==4?121f:t==2?102f:t==3?89f:t==1?74f:84f)*shrink;
        RectF dst = new RectF(x-w/2f, y-h/2f, x+w/2f, y+h/2f);
        zombiePaint.setColorFilter(ZOMBIE_TINTS[t]);
        zombiePaint.setAlpha((int)(255*Math.max(0f,Math.min(1f,opacity))));
        canvas.save();
        canvas.rotate(angleDegrees, x, y);
        canvas.drawBitmap(frame, null, dst, zombiePaint);
        canvas.restore();
        zombiePaint.setColorFilter(null);
        zombiePaint.setAlpha(255);
    }

    private Bitmap firstAvailable(Bitmap[] frames) {
        for (Bitmap b : frames) if (b != null) return b;
        return null;
    }

    void drawMap(Canvas canvas,float timeSeconds,float cameraX,float cameraY) {
        if(mapCache==null)buildMapCache();
        int left=Math.max(0,Math.min(960,(int)cameraX));
        int top=Math.max(0,Math.min(540,(int)cameraY));
        mapSource.set(left,top,left+960,top+540);
        canvas.drawBitmap(mapCache,mapSource,mapDestination,paint);

        // Dynamic warning lamps and toxic leak glows are rendered over the cached world.
        for(int sx=0;sx<2;sx++)for(int sy=0;sy<2;sy++){
            float ox=sx*960f-cameraX,oy=sy*540f-cameraY;
            drawVisibleLamp(canvas,56+ox,150+oy,timeSeconds);
            drawVisibleLamp(canvas,902+ox,150+oy,timeSeconds);
            drawVisibleLamp(canvas,880+ox,430+oy,timeSeconds);
            Paint glow=glowPaint;
            glow.setColor(0x2234f06c);
            canvas.drawOval(774+ox,292+oy,892+ox,350+oy,glow);
            glow.setColor(0x4438a85c);
            canvas.drawOval(794+ox,305+oy,872+ox,342+oy,glow);
        }
    }

    private void buildMapCache() {
        final int mapWidth=1920,mapHeight=1088;
        mapCache=Bitmap.createBitmap(mapWidth,mapHeight,Bitmap.Config.ARGB_8888);
        Canvas world=new Canvas(mapCache);
        int[] pattern={0,1,2,3,4,5,6};
        for(int row=0;row<17;row++){
            for(int col=0;col<30;col++){
                int idx=pattern[(col*3+row*5+((col+row)%4))%pattern.length];
                Bitmap tile=floorTiles[idx];
                if(tile!=null)world.drawBitmap(tile,col*64f,row*64f,paint);
            }
        }
        for(int sx=0;sx<2;sx++)for(int sy=0;sy<2;sy++){
            float ox=sx*960f,oy=sy*540f;
            // Loading-bay lanes, cargo, drums and fixed obstacles.
            Paint detail=detailPaint;
            detail.setColor(0x775e5a38);detail.setStrokeWidth(4f);
            world.drawLine(ox+48,oy+118,ox+912,oy+118,detail);
            world.drawLine(ox+48,oy+470,ox+912,oy+470,detail);
            detail.setColor(0x665f5738);detail.setStrokeWidth(2f);
            for(float x=92;x<880;x+=192)world.drawLine(ox+x,oy+120,ox+x+82,oy+120,detail);
            for(float x=118;x<860;x+=246)world.drawLine(ox+x,oy+468,ox+x+112,oy+468,detail);
            drawCrate(world,ox+105,oy+176,58,48,0);
            drawCrate(world,ox+160,oy+198,46,42,1);
            drawCrate(world,ox+744,oy+148,64,54,2);
            drawCrate(world,ox+804,oy+194,46,42,0);
            drawCrate(world,ox+254,oy+432,70,40,1);
            drawCrate(world,ox+638,oy+418,62,48,2);
            drawBarrel(world,ox+332,oy+170,19,0xffb55a37);
            drawBarrel(world,ox+365,oy+178,19,0xff3f7890);
            drawBarrel(world,ox+690,oy+352,19,0xffb55a37);
            drawBarrel(world,ox+724,oy+362,19,0xff426d85);
            drawFence(world,ox+28,oy+82,904,8);
            drawFence(world,ox+28,oy+506,904,8);
            drawGrate(world,ox+440,oy+162,72,44);
            drawGrate(world,ox+522,oy+382,66,42);
            drawHazardStrip(world,ox+58,oy+462,170,8);
            drawHazardStrip(world,ox+733,oy+250,9,142);
        }
        // A boundary fence closes the exterior edges of the connected depot.
        drawFence(world,28,64,1864,8);
        drawFence(world,28,1016,1864,8);
    }

    private void drawVisibleLamp(Canvas c,float x,float y,float time) {
        if(x<-40||x>1000||y<-40||y>580)return;
        drawLamp(c,x,y,time);
    }

    private void drawCrate(Canvas c,float x,float y,float w,float h,int variant) {
        Paint q = mapPaint;
        q.setColor(0x99000000); c.drawRoundRect(x+4,y+6,x+w+4,y+h+6,5,5,q);
        q.setColor(variant==1?0xff765138:0xff94633d);
        c.drawRoundRect(x,y,x+w,y+h,4,4,q);
        q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(3);q.setColor(0xffc18a54);
        c.drawRoundRect(x+2,y+2,x+w-2,y+h-2,3,3,q);
        c.drawLine(x+5,y+5,x+w-5,y+h-5,q);
        c.drawLine(x+w-5,y+5,x+5,y+h-5,q);
        q.setStyle(Paint.Style.FILL);q.setColor(0x55401f0f);
        c.drawRect(x+w*.44f,y+3,x+w*.56f,y+h-3,q);
    }

    private void drawBarrel(Canvas c,float x,float y,float r,int color) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setColor(0x88000000);c.drawOval(x-r+3,y-r+6,x+r+3,y+r+6,q);
        q.setColor(color);c.drawRoundRect(x-r,y-r,x+r,y+r,6,6,q);
        q.setColor(0xff26383a);q.setStyle(Paint.Style.STROKE);q.setStrokeWidth(3);
        c.drawLine(x-r+2,y-r+7,x+r-2,y-r+7,q);
        c.drawLine(x-r+2,y+r-7,x+r-2,y+r-7,q);
        q.setStyle(Paint.Style.FILL);q.setColor(0x55ffffff);
        c.drawOval(x-r+5,y-r+2,x-r+10,y+r-2,q);
    }

    private void drawFence(Canvas c,float x,float y,float w,float h) {
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setColor(0xff222f34);c.drawRect(x,y,x+w,y+h,q);
        q.setColor(0xff82908a);q.setStrokeWidth(2);
        for(float p=x;p<x+w;p+=22)c.drawLine(p,y,p,y+h,q);
        c.drawLine(x,y+h/2,x+w,y+h/2,q);
        q.setColor(0xffffc36b);q.setStrokeWidth(4);
        for(float p=x+9;p<x+w;p+=88)c.drawLine(p,y-3,p,y+h+3,q);
    }

    private void drawGrate(Canvas c,float x,float y,float w,float h) {
        Paint q=mapPaint;
        q.setColor(0xff1a252a);c.drawRoundRect(x,y,x+w,y+h,3,3,q);
        q.setColor(0xff59696a);q.setStrokeWidth(2);
        for(float a=x+7;a<x+w;a+=10)c.drawLine(a,y+4,a,y+h-4,q);
        for(float b=y+7;b<y+h;b+=10)c.drawLine(x+4,b,x+w-4,b,q);
    }

    private void drawHazardStrip(Canvas c,float x,float y,float w,float h) {
        Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setColor(0xffb58a3f);c.drawRect(x,y,x+w,y+h,q);
        q.setColor(0xff252b2b);
        if(w>h){for(float p=x-3;p<x+w;p+=22)c.drawLine(p,y+h,p+12,y,q);}
        else{for(float p=y-3;p<y+h;p+=22)c.drawLine(x,p,x+w,p+12,q);}
    }

    private void drawLamp(Canvas c,float x,float y,float time) {
        Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);
        float pulse=.55f+.45f*(float)Math.sin(time*2.1f+x*.02f);
        q.setColor((int)(pulse*36)<<24|0xffffbc58);
        c.drawCircle(x,y,34,q);
        q.setColor(0xffffd68a);c.drawCircle(x,y,7,q);
        q.setColor(0xff29363a);c.drawRect(x-3,y+7,x+3,y+42,q);
    }
}
