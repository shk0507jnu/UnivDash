package univdash;

import javax.swing.text.*;
import javax.swing.text.html.*;
import javax.swing.text.html.parser.ParserDelegator;
import java.io.*;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import static univdash.Models.*;

/** Extract linked events from the LMS month grid, ignoring ongoing videos and navigation links. */
public final class CalendarHtmlParser {
    private static final Pattern MONTH=Pattern.compile("(\\d{4})\\s*년\\s*(\\d{1,2})\\s*월");
    private static final Pattern TITLE_DATE=Pattern.compile("(?<!\\d)(?:(20\\d{2})[-./년]\\s*)?(\\d{1,2})[-./월]\\s*(\\d{1,2})(?:일)?(?!\\d)");
    /** Recognize month-grid HTML; a title containing 'calendar' alone does not qualify. */
    public static boolean recognizes(String text){return Pattern.compile("(?is)<table\\b[^>]*\\bclass\\s*=\\s*[\"'][^\"']*\\b(?:calendarmonth|calendartable)\\b").matcher(text).find();}
    /** Parse only the provided HTML. Scripts, remote stylesheets and external resources are not executed. */
    public List<Candidate> analyze(String html) {
        Node root=new Node("root",null,null);Deque<Node> stack=new ArrayDeque<>();stack.push(root);
        try {
            new ParserDelegator().parse(new StringReader(html),new HTMLEditorKit.ParserCallback(){
                @Override public void handleStartTag(HTML.Tag tag,MutableAttributeSet attrs,int pos){Node n=new Node(tag.toString(),attrs,stack.peek());stack.peek().add(n);stack.push(n);}
                @Override public void handleEndTag(HTML.Tag tag,int pos){while(stack.size()>1){Node n=stack.pop();if(n.tag.equals(tag.toString()))break;}}
                @Override public void handleSimpleTag(HTML.Tag tag,MutableAttributeSet attrs,int pos){stack.peek().add(new Node(tag.toString(),attrs,stack.peek()));}
                @Override public void handleText(char[] text,int pos){if(!stack.peek().tag.equals("script")&&!stack.peek().tag.equals("style"))stack.peek().parts.add(new String(text));}
            },true);
        }catch(IOException e){throw new IllegalArgumentException("HTML 달력을 읽을 수 없습니다.",e);}
        List<Node> nodes=root.all();YearMonth month=null;String base="";
        for(Node n:nodes){
            if(n.hasClass("current")){Matcher m=MONTH.matcher(n.text());if(m.find())try{month=YearMonth.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)));}catch(DateTimeException ignored){}}
            if(n.tag.equals("base"))try{base=Links.validate(n.href);}catch(IllegalArgumentException ignored){}
        }
        // An absolute calendar day link supplies a base for relative event links in copied fragments.
        if(base.isEmpty())for(Node n:nodes)if(n.tag.equals("a")&&n.href.matches("https?://[^ ]*/calendar/.*")){try{base=Links.validate(n.href);break;}catch(IllegalArgumentException ignored){}}
        LinkedHashMap<String,Candidate> found=new LinkedHashMap<>();
        for(Node link:nodes){
            if(!link.tag.equals("a")||link.href.isBlank()||link.text().isBlank())continue;
            Node li=link.ancestor("li"),cell=link.ancestor("td"),table=link.ancestor("table");
            if(li==null||cell==null||table==null||!(table.hasClass("calendarmonth")||table.hasClass("calendartable")))continue;
            if(!li.hasPrefixClass("calendar_event_")||li.hasClass("events-underway"))continue;
            if(link.href.matches("(?i).*/mod/(vod|video)/.*")||li.all().stream().anyMatch(n->n.src.matches("(?i).*/(?:vod|video)/.*")))continue;
            String url="",warning="LMS 달력 일정 · 제목과 마감일 확인";
            try{URI raw=URI.create(link.href);url=Links.validate(raw.isAbsolute()?link.href:base.isEmpty()?link.href:URI.create(base).resolve(raw).toString());}
            catch(IllegalArgumentException e){warning+=" · 원문 링크를 확인하세요";}
            LocalDate date=null;
            if(month!=null)for(Node n:cell.all())if(!n.tag.equals("td")&&n.hasClass("day")&&n.text().matches("\\d{1,2}")){
                try{date=month.atDay(Integer.parseInt(n.text()));}catch(DateTimeException ignored){}break;
            }
            if(date==null&&!url.isEmpty()){
                Matcher timestamp=Pattern.compile("(?:[?&])time=(\\d{9,12})(?:[&#]|$)").matcher(url);
                if(timestamp.find())try{date=Instant.ofEpochSecond(Long.parseLong(timestamp.group(1))).atZone(ZoneId.of("Asia/Seoul")).toLocalDate();warning+=" · 링크 날짜 사용";}catch(DateTimeException ignored){}
            }
            if(date==null)throw new IllegalArgumentException("달력의 연·월·일을 찾지 못했습니다. 월 제목을 포함해 달력 전체를 다시 복사하세요.");
            String title=link.text();if(title.length()>150)throw new IllegalArgumentException("150자를 넘는 일정 제목이 있습니다. 원문에서 줄여 주세요.");
            Matcher titleDate=TITLE_DATE.matcher(title);
            while(titleDate.find())try{
                LocalDate stated=LocalDate.of(titleDate.group(1)==null?date.getYear():Integer.parseInt(titleDate.group(1)),Integer.parseInt(titleDate.group(2)),Integer.parseInt(titleDate.group(3)));
                if(!stated.equals(date))warning+=" · 제목 "+stated+" / 달력 "+date+" 불일치";
            }catch(DateTimeException e){warning+=" · 제목 날짜가 유효하지 않음";}
            String identity=url.isEmpty()?title+"|"+date:url;
            found.putIfAbsent(identity,new Candidate(title,date.toString(),Priority.NORMAL,"달력 "+date+" · "+title,warning,url));
            if(found.size()>500)throw new IllegalArgumentException("후보가 500개를 넘습니다.");
        }
        return List.copyOf(found.values());
    }
    private static final class Node {
        final String tag,classes,href,src;final Node parent;final List<Object> parts=new ArrayList<>();final List<Node> children=new ArrayList<>();
        Node(String tag,MutableAttributeSet attrs,Node parent){this.tag=tag;this.parent=parent;classes=attr(attrs,HTML.Attribute.CLASS);href=attr(attrs,HTML.Attribute.HREF);src=attr(attrs,HTML.Attribute.SRC);}
        static String attr(MutableAttributeSet a,Object key){return a==null?"":Objects.toString(a.getAttribute(key),"");}
        boolean hasClass(String value){return Arrays.asList(classes.split("\\s+")).contains(value);}
        boolean hasPrefixClass(String prefix){return Arrays.stream(classes.split("\\s+")).anyMatch(c->c.startsWith(prefix));}
        Node ancestor(String value){for(Node n=parent;n!=null;n=n.parent)if(n.tag.equals(value))return n;return null;}
        void add(Node n){children.add(n);parts.add(n);}
        String text(){StringBuilder s=new StringBuilder();for(Object p:parts)s.append(p instanceof Node n?n.text():p);return s.toString().replace('\u00a0',' ').replaceAll("\\s+"," ").strip();}
        List<Node> all(){List<Node> list=new ArrayList<>();list.add(this);for(Node n:children)list.addAll(n.all());return list;}
    }
}
