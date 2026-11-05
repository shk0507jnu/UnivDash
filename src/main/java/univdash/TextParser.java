package univdash;

import java.time.*;
import java.util.*;
import java.util.regex.*;
import static univdash.Models.*;

/** Conservative date extraction from manually copied page text. No browser credentials are accessed. */
public final class TextParser {
    private static final Pattern DATE=Pattern.compile("(?<![\\d./-])(?:(?<year>(?:19|20|21)\\d{2})\\s*(?:[./-]|년)\\s*)?(?<month>\\d{1,2})\\s*(?:[./-]|월)\\s*(?<day>\\d{1,2})(?:\\s*일)?(?!\\d)");
    /**
     * Extract candidates without writing to storage. Missing years use the supplied reference year.
     * Multiple dates and invalid dates retain evidence and require explicit user review.
     * @param text copied page text (maximum {@link ImportLimits#MAX_TEXT_CHARS} UTF-16 units)
     * @param year reference year for month/day patterns
     * @return editable candidates, including warnings
     */
    public List<Candidate> analyze(String text,int year) {
        if(text==null || text.isBlank()) throw new IllegalArgumentException("분석할 텍스트를 붙여넣으세요.");
        ImportLimits.checkLength(text.length());
        if(year<1900||year>2199) throw new IllegalArgumentException("기준 연도는 1900~2199입니다.");
        if(CalendarHtmlParser.recognizes(text))return new CalendarHtmlParser().analyze(text);
        if(Pattern.compile("(?is)<(?:!doctype|html|table|script)\\b").matcher(text).find())throw new IllegalArgumentException("LMS 월간 달력 HTML을 찾지 못했습니다. 달력 전체를 복사하거나 일반 텍스트를 입력하세요.");
        List<Candidate> result=new ArrayList<>();String previous="";
        for(String raw:text.split("\\R")) {
            String line=raw.strip();if(line.isEmpty())continue;
            Matcher matcher=DATE.matcher(line);List<Candidate> row=new ArrayList<>();
            while(matcher.find()) {
                int y=matcher.group("year")==null?year:Integer.parseInt(matcher.group("year"));
                String date=String.format("%04d-%02d-%02d",y,Integer.parseInt(matcher.group("month")),Integer.parseInt(matcher.group("day")));
                String warning=matcher.group("year")==null?"연도 추정 · 확인 필요":"날짜·제목 확인 필요";
                try{LocalDate.parse(date);}catch(DateTimeException e){warning="유효하지 않은 날짜 · 수정 필요";}
                String title=DATE.matcher(line).replaceAll("").replaceAll("(?:제출\\s*마감|마감일|제출일|기한|마감|까지|제출)\\s*[:：]?","").replaceAll("^[\\s:：~–—-]+|[\\s:：~–—-]+$","").strip();
                if(title.isBlank())title=previous.isBlank()?"제목을 입력하세요":previous;
                if(title.length()>150)title=title.substring(0,150);
                row.add(new Candidate(title,date,Priority.NORMAL,line,warning));
            }
            boolean multiple=row.size()>1;
            for(Candidate c:row) result.add(new Candidate(c.title(),c.date(),c.priority(),c.evidence(),(multiple?"여러 날짜 중 마감일 선택 · ":"")+c.warning()));
            if(result.size()>500)throw new IllegalArgumentException("후보가 500개를 넘습니다. 필요한 부분만 복사하세요.");
            previous=line;
        }
        return List.copyOf(result);
    }
}
