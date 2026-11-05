package univdash;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import static univdash.Models.*;

/** HTTP adapter for a separately running UnivDash sharing server. */
public final class ShareClient {
    private final String base;
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    /** A newly issued read code and private owner credential. */
    public record Issued(String code,String token) {}
    /** Use the same server URL on the author and subscriber clients. */
    public ShareClient(String base) {
        URI uri=URI.create(base);
        if(!Set.of("http","https").contains(uri.getScheme())||uri.getHost()==null||uri.getUserInfo()!=null||uri.getQuery()!=null||uri.getFragment()!=null||!(uri.getPath().isEmpty()||uri.getPath().equals("/")))
            throw new IllegalArgumentException("서버 주소는 http(s)://호스트:포트 형식입니다.");
        this.base=base.replaceAll("/+$","");
    }
    /** Publish a read-only group. The code expires after 30 days on the bundled server. */
    public Issued issue(List<Task> tasks) throws IOException {
        Properties p=new Properties();p.setProperty("count",String.valueOf(tasks.size()));
        for(int i=0;i<tasks.size();i++)Store.writeTask(p,"task."+i+".",tasks.get(i),false);
        Properties result=request("POST","/shares",p,"");
        return new Issued(Store.required(result,"code"),Store.required(result,"token"));
    }
    /** Read the latest shared snapshot; owner credentials are never returned. */
    public List<Task> fetch(String code) throws IOException {
        Properties p=request("GET","/shares/"+code(code),null,"");List<Task> result=new ArrayList<>();
        for(int i=0;i<Store.count(p,"count");i++)result.add(Store.readTask(p,"task."+i+"."));
        return List.copyOf(result);
    }
    /** Update a shared status using the private owner token. Subscribers cannot call this successfully. */
    public void update(Task task,boolean completed) throws IOException {
        Properties p=new Properties();p.setProperty("id",task.remoteId());p.setProperty("completed",String.valueOf(completed));
        request("POST","/shares/"+code(task.shareCode())+"/status",p,task.ownerToken());
    }
    static String code(String code) {
        String value=code.strip().toUpperCase(Locale.ROOT);
        if(!value.matches("[A-F0-9]{12}"))throw new IllegalArgumentException("공유 코드는 영문 A~F와 숫자 12자리입니다.");
        return value;
    }
    private Properties request(String method,String path,Properties body,String token) throws IOException {
        HttpRequest.Builder builder=HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(8));
        if(!token.isEmpty())builder.header("Authorization","Bearer "+token);
        if(body==null)builder.GET();else{ByteArrayOutputStream bytes=new ByteArrayOutputStream();body.storeToXML(bytes,"UnivDash","UTF-8");builder.header("Content-Type","application/xml").method(method,HttpRequest.BodyPublishers.ofByteArray(bytes.toByteArray()));}
        try {
            HttpResponse<InputStream> response=http.send(builder.build(),HttpResponse.BodyHandlers.ofInputStream());
            try(InputStream stream=response.body()) {
                byte[] bytes=stream.readNBytes(1_000_001);if(bytes.length>1_000_000)throw new IOException("서버 응답이 너무 큽니다.");
                Properties result=new Properties();result.loadFromXML(new ByteArrayInputStream(bytes));
                if(response.statusCode()!=200)throw new IOException(result.getProperty("error","서버 오류: "+response.statusCode()));
                return result;
            }
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException("통신이 취소되었습니다.",e);}
    }
}
