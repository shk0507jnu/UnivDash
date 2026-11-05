package univdash;

import java.io.*;
import java.util.Properties;

/** Application metadata loaded from the packaged runtime resource. */
public final class AppInfo {
    private static final Properties VALUES=new Properties();
    static {
        try(InputStream in=AppInfo.class.getResourceAsStream("/univdash.properties")){
            if(in!=null)VALUES.load(in);
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    private AppInfo(){}
    public static String version(){return VALUES.getProperty("app.version","unknown");}
}
