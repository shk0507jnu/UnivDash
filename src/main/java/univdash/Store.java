package univdash;

import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import static univdash.Models.*;

/** UTF-8 XML properties persistence. Writes replace the old file atomically. */
public final class Store implements AutoCloseable {
    private final Path file;
    private final FileChannel channel;
    private final FileLock lock;
    /** Open and exclusively lock a profile. Two clients must use different profiles. */
    public Store(Path file) throws IOException {
        this.file = file.toAbsolutePath();
        Files.createDirectories(this.file.getParent());
        channel = FileChannel.open(this.file.resolveSibling(this.file.getFileName()+".lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            lock = channel.tryLock();
            if (lock == null) throw new IOException("이미 실행 중인 프로필입니다. 다른 --data 경로를 사용하세요.");
        } catch (IOException | RuntimeException e) { channel.close(); throw e; }
    }
    /** Load a snapshot, or return an empty default profile. A corrupt file is never silently reset. */
    public State load() throws IOException {
        if (!Files.exists(file)) return new State(List.of(new Category("general","기본","#4768E8","")),List.of());
        try {
            Properties p = read(file);
            if (!"1".equals(p.getProperty("schema"))) throw new IOException("지원하지 않는 데이터 형식입니다.");
            List<Category> cats = new ArrayList<>();
            for (int i=0;i<count(p,"category.count");i++) {
                String k="category."+i+".";
                cats.add(new Category(required(p,k+"id"),required(p,k+"name"),required(p,k+"color"),p.getProperty(k+"tags","")));
            }
            List<Task> tasks = new ArrayList<>();
            for (int i=0;i<count(p,"task.count");i++) tasks.add(readTask(p,"task."+i+"."));
            Set<String> ids = new HashSet<>();
            for (Category c:cats) if (!ids.add(c.id())) throw new IOException("중복 분류 ID");
            Set<String> taskIds = new HashSet<>();
            for (Task t:tasks) if (!ids.contains(t.categoryId()) || !taskIds.add(t.id())) throw new IOException("잘못된 일정 연결");
            return new State(cats,tasks);
        } catch (RuntimeException e) { throw new IOException("데이터 파일을 읽을 수 없습니다. 원본을 보존하고 백업을 확인하세요.",e); }
    }
    /** Persist the entire snapshot before the service publishes it to the UI. */
    public void save(State state) throws IOException {
        Properties p=new Properties();p.setProperty("schema","1");
        p.setProperty("category.count",String.valueOf(state.categories().size()));
        for(int i=0;i<state.categories().size();i++) {
            Category c=state.categories().get(i);String k="category."+i+".";
            p.setProperty(k+"id",c.id());p.setProperty(k+"name",c.name());p.setProperty(k+"color",c.color());p.setProperty(k+"tags",c.tags());
        }
        p.setProperty("task.count",String.valueOf(state.tasks().size()));
        for(int i=0;i<state.tasks().size();i++) writeTask(p,"task."+i+".",state.tasks().get(i),true);
        atomicWrite(file,p);
    }
    static int count(Properties p,String key) { int n=Integer.parseInt(required(p,key));if(n<0 || n>10000) throw new IllegalArgumentException("항목 수 초과");return n; }
    static String required(Properties p,String key) { String s=p.getProperty(key);if(s==null) throw new IllegalArgumentException("필수 값 누락: "+key);return s; }
    static boolean bool(Properties p,String key) { String s=required(p,key);if(!s.equals("true")&&!s.equals("false"))throw new IllegalArgumentException("잘못된 상태");return Boolean.parseBoolean(s); }
    static Properties read(Path path) throws IOException { try(InputStream in=Files.newInputStream(path)){ Properties p=new Properties();p.loadFromXML(in);return p; } }
    static void atomicWrite(Path file,Properties p) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp=Files.createTempFile(file.toAbsolutePath().getParent(),"univdash-",".tmp");
        try {
            try(OutputStream out=Files.newOutputStream(temp)){ p.storeToXML(out,"UnivDash data - keep private","UTF-8"); }
            try(FileChannel c=FileChannel.open(temp,StandardOpenOption.WRITE)){c.force(true);}
            Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }
    static Task readTask(Properties p,String k) {
        String d=p.getProperty(k+"due","");
        return new Task(required(p,k+"id"),required(p,k+"title"),p.getProperty(k+"category","general"),d.isBlank()?null:LocalDate.parse(d),
            Priority.valueOf(required(p,k+"priority")),bool(p,k+"completed"),Long.parseLong(required(p,k+"created")),
            p.getProperty(k+"code",""),p.getProperty(k+"remote",""),p.getProperty(k+"token",""),p.getProperty(k+"sourceUrl",""));
    }
    static void writeTask(Properties p,String k,Task t,boolean secrets) {
        p.setProperty(k+"id",t.id());p.setProperty(k+"title",t.title());p.setProperty(k+"category",t.categoryId());
        p.setProperty(k+"due",t.due()==null?"":t.due().toString());p.setProperty(k+"priority",t.priority().name());
        p.setProperty(k+"completed",String.valueOf(t.completed()));p.setProperty(k+"created",String.valueOf(t.createdAt()));
        p.setProperty(k+"sourceUrl",t.sourceUrl());
        if(secrets){p.setProperty(k+"code",t.shareCode());p.setProperty(k+"remote",t.remoteId());p.setProperty(k+"token",t.ownerToken());}
    }
    @Override public void close() throws IOException { if(lock.isValid())lock.release();channel.close(); }
}
