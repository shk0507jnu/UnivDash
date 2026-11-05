package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** Shared input validation, not an application use case. */
final class InputValidation {
    private InputValidation(){}
    static String key(String title,LocalDate due,String cat) {return cat+"\u0000"+title.strip().toLowerCase(Locale.ROOT)+"\u0000"+due;}
    static String clean(String value,int max,String label) {if(value==null||value.isBlank()||value.strip().length()>max)throw new IllegalArgumentException(label+"은 1~"+max+"자로 입력하세요.");return value.strip();}
    static LocalDate parseDate(String date) {try{return date.isBlank()?null:LocalDate.parse(date.strip());}catch(DateTimeException e){throw new IllegalArgumentException("날짜는 YYYY-MM-DD 형식의 실제 날짜로 입력하세요: "+date);}}
}
