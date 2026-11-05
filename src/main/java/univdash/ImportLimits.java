package univdash;

import java.util.Locale;

/** One shared size policy for clipboard reads and parser input (Java UTF-16 character units). */
public final class ImportLimits {
    /** Accommodates full LMS pages and browser-added clipboard markup. */
    public static final int MAX_TEXT_CHARS=5_000_000;
    private ImportLimits(){}
    /** Reject oversized input without truncating a calendar or silently losing links. */
    public static void checkLength(int length){
        if(length>MAX_TEXT_CHARS)throw new IllegalArgumentException(String.format(Locale.ROOT,
            "텍스트는 %,d자 이하로 입력하세요. (현재 최소 %,d자)",MAX_TEXT_CHARS,length));
    }
}
