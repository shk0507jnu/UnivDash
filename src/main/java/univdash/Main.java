package univdash;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;

/** Desktop entry point. Requires Java 17 or newer. */
public final class Main {
    private Main(){}
    /** Apply a portable Swing look and feel with Korean-capable font fallbacks. */
    public static void theme()throws Exception {
        UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        String font="Dialog";for(String s:GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())if(s.equals("맑은 고딕")||s.equals("Malgun Gothic"))font=s;
        for(Object key:UIManager.getDefaults().keySet())if(UIManager.get(key) instanceof javax.swing.plaf.FontUIResource)UIManager.put(key,new javax.swing.plaf.FontUIResource(font,Font.PLAIN,13));
    }
    /** Usage: java -jar UnivDash.jar [--data path.xml] [--server http://127.0.0.1:8765]. */
    public static void main(String[] args){
        try{
            Path data=Path.of("data/profile.xml");String server="http://127.0.0.1:8765";
            for(int i=0;i<args.length;i++){if(args[i].equals("--data")&&i+1<args.length)data=Path.of(args[++i]);else if(args[i].equals("--server")&&i+1<args.length)server=args[++i];else throw new IllegalArgumentException("사용법: --data path.xml --server http://host:8765");}
            Store store=new Store(data);TaskService service;
            try{service=new TaskService(store,new ShareClient(server));}catch(Exception e){store.close();throw e;}
            Runtime.getRuntime().addShutdownHook(new Thread(()->{try{store.close();}catch(Exception ignored){}}));
            String endpoint=server;theme();SwingUtilities.invokeLater(()->{
                DashboardFrame frame=new DashboardFrame(service,endpoint);frame.addWindowListener(new WindowAdapter(){@Override public void windowClosed(WindowEvent e){try{store.close();}catch(Exception ignored){}System.exit(0);}});frame.setVisible(true);
            });
        }catch(Exception e){System.err.println("UnivDash: "+e.getMessage());JOptionPane.showMessageDialog(null,e.getMessage(),"UnivDash 시작 실패",JOptionPane.ERROR_MESSAGE);System.exit(1);}
    }
}
