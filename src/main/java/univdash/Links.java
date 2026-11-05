package univdash;

import java.net.URI;

/** Validation for user-triggered source links. No link is fetched during import. */
public final class Links {
    private Links() {}
    /** Return an HTTP(S) URL or an empty string; reject executable/local-file URLs. */
    public static String validate(String value) {
        String url=value==null?"":value.strip();if(url.isEmpty())return "";
        try {
            URI uri=URI.create(url);
            if(url.length()>4096||uri.getUserInfo()!=null||uri.getHost()==null||
                !("https".equalsIgnoreCase(uri.getScheme())||"http".equalsIgnoreCase(uri.getScheme())))throw new IllegalArgumentException();
            return url;
        }catch(IllegalArgumentException e){throw new IllegalArgumentException("원문 링크는 http:// 또는 https:// 주소여야 합니다.");}
    }
}
