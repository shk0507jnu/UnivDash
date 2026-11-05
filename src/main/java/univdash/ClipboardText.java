package univdash;

import java.awt.datatransfer.*;
import java.io.*;

/** Preserve HTML links when the user pastes a calendar; keep plain-text paste for other content. */
public final class ClipboardText {
    private ClipboardText(){}
    /** Read an explicitly supplied clipboard value; this method never monitors the clipboard. */
    public static String read(Transferable contents)throws IOException,UnsupportedFlavorException {
        if(contents==null)return "";
        IOException htmlError=null;
        for(DataFlavor flavor:contents.getTransferDataFlavors())if(flavor.isMimeTypeEqual("text/html")&&flavor.isFlavorTextType()){
            try(Reader reader=flavor.getReaderForText(contents)){
                String text=readLimited(reader);if(CalendarHtmlParser.recognizes(text))return text;
            }catch(IOException|UnsupportedFlavorException|IllegalArgumentException e){htmlError=new IOException(e.getMessage(),e);}
        }
        if(contents.isDataFlavorSupported(DataFlavor.stringFlavor)){
            String plain=(String)contents.getTransferData(DataFlavor.stringFlavor);ImportLimits.checkLength(plain.length());return plain;
        }
        if(htmlError!=null)throw htmlError;
        throw new IOException("클립보드에 텍스트가 없습니다.");
    }
    private static String readLimited(Reader reader)throws IOException {
        StringBuilder s=new StringBuilder();char[] buffer=new char[4096];int n;
        while((n=reader.read(buffer))!=-1){ImportLimits.checkLength(s.length()+n);s.append(buffer,0,n);}return s.toString();
    }
}
