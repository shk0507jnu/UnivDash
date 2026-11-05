package univdash;

import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static univdash.Models.*;

/** Small persistent beta sharing server; bind to loopback unless explicitly configured otherwise. */
public final class ShareServer implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService executor=Executors.newFixedThreadPool(4);
    private final Path directory;
    private final Store directoryLock;
    /** Bind a server. Port zero selects an available port, useful for integration tests. */
    public ShareServer(String host,int port,Path directory) throws IOException {
        this.directory=directory.toAbsolutePath();Files.createDirectories(this.directory);
        directoryLock=new Store(this.directory.resolve("server-lock.xml"));
        try{server=HttpServer.create(new InetSocketAddress(host,port),32);}catch(IOException e){directoryLock.close();throw e;}
        server.setExecutor(executor);server.createContext("/shares",this::handle);server.start();
    }
    /** The actual bound port. */
    public int port(){return server.getAddress().getPort();}
    private synchronized void handle(HttpExchange ex) throws IOException {
        try {
            String[] path=ex.getRequestURI().getPath().split("/");String method=ex.getRequestMethod();
            Properties response=new Properties();
            if(path.length==2&&method.equals("POST")) {
                Properties data=body(ex);int n=Store.count(data,"count");
                if(n<1||n>200)throw new IllegalArgumentException("공유는 1~200개 일정만 가능합니다.");
                Properties stored=new Properties();stored.setProperty("count",String.valueOf(n));Set<String> ids=new HashSet<>();
                for(int i=0;i<n;i++){
                    Task t=Store.readTask(data,"task."+i+".");
                    if(t.id().length()>80||t.title().isBlank()||t.title().length()>150||!ids.add(t.id()))throw new IllegalArgumentException("잘못된 일정입니다.");
                    Store.writeTask(stored,"task."+i+".",t,false);
                }
                String code;
                do{code=UUID.randomUUID().toString().replace("-","").substring(0,12).toUpperCase(Locale.ROOT);}while(Files.exists(directory.resolve(code+".xml")));
                String token=UUID.randomUUID().toString()+UUID.randomUUID();
                stored.setProperty("token",token);stored.setProperty("expires",Instant.now().plus(Duration.ofDays(30)).toString());
                Store.atomicWrite(directory.resolve(code+".xml"),stored);
                response.setProperty("code",code);response.setProperty("token",token);
            } else if(path.length>=3&&path.length<=4) {
                String code=ShareClient.code(path[2]);Path file=directory.resolve(code+".xml");
                if(!Files.exists(file)){send(ex,404,error("존재하지 않는 공유 코드입니다."));return;}
                Properties data=Store.read(file);
                if(Instant.now().isAfter(Instant.parse(Store.required(data,"expires")))){send(ex,410,error("만료된 공유 코드입니다."));return;}
                if(path.length==3&&method.equals("GET")) {
                    response.putAll(data);response.remove("token");
                } else if(path.length==4&&path[3].equals("status")&&method.equals("POST")) {
                    String supplied=Objects.toString(ex.getRequestHeaders().getFirst("Authorization"),"");
                    if(!MessageDigest.isEqual(supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8),("Bearer "+Store.required(data,"token")).getBytes(java.nio.charset.StandardCharsets.UTF_8))){send(ex,403,error("작성자만 상태를 변경할 수 있습니다."));return;}
                    Properties change=body(ex);boolean completed=Store.bool(change,"completed");String id=Store.required(change,"id");boolean found=false;
                    for(int i=0;i<Store.count(data,"count");i++)if(id.equals(data.getProperty("task."+i+".id"))){data.setProperty("task."+i+".completed",String.valueOf(completed));found=true;}
                    if(!found){send(ex,404,error("일정이 없습니다."));return;}
                    Store.atomicWrite(file,data);response.setProperty("ok","true");
                } else {send(ex,405,error("지원하지 않는 요청입니다."));return;}
            } else {send(ex,404,error("경로를 찾을 수 없습니다."));return;}
            send(ex,200,response);
        }catch(IllegalArgumentException e){send(ex,400,error(e.getMessage()));}
        catch(IOException e){send(ex,500,error("서버 저장 또는 요청 처리에 실패했습니다."));}
        finally{ex.close();}
    }
    private static Properties body(HttpExchange ex)throws IOException {
        byte[] bytes=ex.getRequestBody().readNBytes(1_000_001);if(bytes.length>1_000_000)throw new IllegalArgumentException("요청이 너무 큽니다.");
        Properties p=new Properties();p.loadFromXML(new ByteArrayInputStream(bytes));return p;
    }
    private static Properties error(String message){Properties p=new Properties();p.setProperty("error",message);return p;}
    private static void send(HttpExchange ex,int status,Properties p)throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();p.storeToXML(out,"UnivDash response","UTF-8");byte[] bytes=out.toByteArray();
        ex.getResponseHeaders().set("Content-Type","application/xml; charset=utf-8");ex.sendResponseHeaders(status,bytes.length);ex.getResponseBody().write(bytes);
    }
    @Override public void close() throws IOException {server.stop(0);executor.shutdownNow();directoryLock.close();}
    /** Usage: ShareServer [port] [data directory] [bind address]. */
    public static void main(String[] args)throws Exception {
        int port=args.length>0?Integer.parseInt(args[0]):8765;Path data=Path.of(args.length>1?args[1]:"data/server");String host=args.length>2?args[2]:"127.0.0.1";
        ShareServer server=new ShareServer(host,port,data);Runtime.getRuntime().addShutdownHook(new Thread(()->{try{server.close();}catch(IOException ignored){}}));
        System.out.println("UnivDash sharing server: http://"+host+":"+server.port());
    }
}
