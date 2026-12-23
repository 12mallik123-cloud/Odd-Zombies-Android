package com.oddzombies.game;

import android.os.Handler;
import android.os.Looper;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Best-effort LAN discovery and UDP position sync for trusted local Wi-Fi/hotspot games. */
public final class LocalMultiplayer {
    public interface Listener {
        void onStatus(String status);
        void onRemotePlayer(float x, float y, int hp, boolean visible);
    }
    private static final int PORT = 47621;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Map<String, Peer> peers = new ConcurrentHashMap<>();
    private volatile boolean running, host;
    private volatile DatagramSocket socket;
    private volatile InetAddress hostAddress;
    private volatile float localX, localY;
    private volatile int localHp = 100;
    private volatile float remoteX = 480, remoteY = 280;
    private volatile int remoteHp = 100;
    private volatile long lastRemoteAt;
    private static final class Peer {
        final InetAddress address; final int port;
        Peer(InetAddress a,int p){address=a;port=p;}
    }
    public LocalMultiplayer(Listener listener){this.listener=listener;}

    public void startHost(){
        stopSocketOnly(); host=true; running=true;
        io.execute(()->{
            try{
                DatagramSocket s=new DatagramSocket(null);
                s.setReuseAddress(true);s.bind(new InetSocketAddress(PORT));s.setBroadcast(true);socket=s;
                status("HOST READY • waiting for players");
                byte[] buf=new byte[512];
                while(running&&host){
                    DatagramPacket p=new DatagramPacket(buf,buf.length);s.receive(p);
                    String msg=new String(p.getData(),p.getOffset(),p.getLength(),"UTF-8");
                    if("ODD_DISCOVER".equals(msg)){
                        send(s,"ODD_HOST|"+PORT,p.getAddress(),p.getPort());
                    }else if(msg.startsWith("JOIN|")){
                        String key=p.getAddress().getHostAddress()+":"+p.getPort();
                        peers.put(key,new Peer(p.getAddress(),p.getPort()));
                        status("PLAYER CONNECTED • "+peers.size()+" peer(s)");
                        send(s,"WELCOME",p.getAddress(),p.getPort());
                    }else if(msg.startsWith("POS|")){
                        parsePosition(msg);
                    }
                }
            }catch(Exception ex){if(running)status("HOST ERROR • "+ex.getClass().getSimpleName());}
        });
        io.execute(this::hostBroadcastLoop);
    }
    private void hostBroadcastLoop(){
        while(running&&host){
            try{
                DatagramSocket s=socket;
                if(s!=null){
                    String msg="STATE|"+localX+"|"+localY+"|"+localHp;
                    for(Peer p:peers.values())send(s,msg,p.address,p.port);
                }
                Thread.sleep(80);
            }catch(Exception ignored){}
        }
    }
    public void discoverAndJoin(){
        stopSocketOnly();host=false;running=true;
        io.execute(()->{
            try{
                DatagramSocket s=new DatagramSocket();s.setBroadcast(true);s.setSoTimeout(6500);socket=s;
                byte[] hello="ODD_DISCOVER".getBytes("UTF-8");
                s.send(new DatagramPacket(hello,hello.length,InetAddress.getByName("255.255.255.255"),PORT));
                status("SEARCHING FOR HOST…");
                byte[] buf=new byte[512];DatagramPacket p=new DatagramPacket(buf,buf.length);s.receive(p);
                String msg=new String(p.getData(),p.getOffset(),p.getLength(),"UTF-8");
                if(!msg.startsWith("ODD_HOST|"))throw new IllegalStateException("No host found");
                hostAddress=p.getAddress();
                send(s,"JOIN|PLAYER",hostAddress,PORT);
                s.setSoTimeout(0);status("CONNECTED • "+hostAddress.getHostAddress());
                receiveClientLoop(s);
            }catch(Exception ex){if(running)status("JOIN FAILED • check same hotspot");}
        });
    }
    private void receiveClientLoop(DatagramSocket s){
        byte[] buf=new byte[512];
        while(running&&!host){
            try{
                DatagramPacket p=new DatagramPacket(buf,buf.length);s.receive(p);
                String msg=new String(p.getData(),p.getOffset(),p.getLength(),"UTF-8");
                if(msg.startsWith("STATE|"))parsePosition(msg);
            }catch(Exception ex){if(running)status("CONNECTION LOST");break;}
        }
    }
    public void updateLocal(float x,float y,int hp){
        localX=x;localY=y;localHp=hp;
        if(running&&!host&&socket!=null&&hostAddress!=null){
            io.execute(()->{try{send(socket,"POS|"+x+"|"+y+"|"+hp,hostAddress,PORT);}catch(Exception ignored){}});
        }
    }
    private void parsePosition(String msg){
        try{
            String[] a=msg.split("\\|");
            if(a.length<4)return;
            remoteX=Float.parseFloat(a[1]);remoteY=Float.parseFloat(a[2]);
            remoteHp=Integer.parseInt(a[3]);lastRemoteAt=System.currentTimeMillis();
            main.post(()->listener.onRemotePlayer(remoteX,remoteY,remoteHp,true));
        }catch(Exception ignored){}
    }
    private void send(DatagramSocket s,String msg,InetAddress address,int port)throws Exception{
        byte[] b=msg.getBytes("UTF-8");s.send(new DatagramPacket(b,b.length,address,port));
    }
    private void status(String s){main.post(()->listener.onStatus(s));}
    private void stopSocketOnly(){running=false;DatagramSocket old=socket;socket=null;if(old!=null)old.close();peers.clear();}
    public void close(){stopSocketOnly();io.shutdownNow();}
}
