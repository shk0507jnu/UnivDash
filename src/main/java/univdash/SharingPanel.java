package univdash;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import static univdash.Models.*;

/** Shared-code issuing, explicit preview/import, and refresh controls. */
public final class SharingPanel extends JPanel {
    final DashboardFrame frame;
    final JTextField code=new JTextField(18);
    final JComboBox<Category> category=new JComboBox<>();
    final JTextArea preview=new JTextArea();
    final JLabel lastRefresh=new JLabel("아직 새로고침하지 않았습니다.");
    String previewed="";
    /** Build the sharing form. */
    public SharingPanel(DashboardFrame frame,String server){
        super(new BorderLayout(12,16));this.frame=frame;setBorder(new EmptyBorder(20,18,18,18));
        JPanel top=new JPanel();top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        top.add(new JLabel("공유 서버: "+server));top.add(Box.createVerticalStrut(15));top.add(new JLabel("작성자 · 대시보드에서 일정을 선택하고 코드를 발급하세요."));
        JPanel issue=new JPanel(new FlowLayout(FlowLayout.LEFT));issue.add(DashboardFrame.button("선택 일정 코드 발급",()->{List<String> ids=frame.selectedIds();frame.work("공유 코드 발급 중",()->frame.service.shareIssue.execute(ids),value->{code.setText(value);previewed="";preview.setText("발급한 코드: "+value+"\n\n참여자는 같은 서버에서 이 코드를 입력하세요.\n코드 유효기간은 발급일로부터 30일입니다.\n작성자 상태 변경은 서버 실행 중에 가능합니다.");frame.message("공유 코드를 발급했습니다.");});}));top.add(issue);
        top.add(Box.createVerticalStrut(15));top.add(new JLabel("참여자 · 코드를 조회하고 미리보기를 확인한 뒤 등록하세요."));
        JPanel receive=new JPanel(new FlowLayout(FlowLayout.LEFT));receive.add(new JLabel("코드"));receive.add(code);receive.add(new JLabel("저장 과목"));receive.add(category);
        receive.add(DashboardFrame.button("조회",()->{String value=code.getText();frame.work("공유 일정 조회 중",()->frame.service.shareImport.preview(value),tasks->{previewed=value.strip().toUpperCase(java.util.Locale.ROOT);StringBuilder b=new StringBuilder("공유 일정 "+tasks.size()+"개 · 참여자는 읽기 전용\n\n");for(Task t:tasks)b.append(t.completed()?"[완료] ":"[미완료] ").append(t.title()).append("   /   ").append(t.due()==null?"마감 미지정":t.due()).append('\n');preview.setText(b.toString());frame.message("미리보기를 확인한 뒤 등록하세요.");});}));
        receive.add(DashboardFrame.button("확인 후 등록",()->{String value=code.getText().strip().toUpperCase(java.util.Locale.ROOT);Category cat=(Category)category.getSelectedItem();if(!value.equals(previewed)||cat==null){frame.message("먼저 입력한 코드를 조회하세요.");return;}frame.work("공유 일정 등록 중",()->frame.service.shareImport.execute(value,cat.id()),result->frame.message(result.added()+"개 등록 / "+result.duplicates()+"개 중복 제외"));}));top.add(receive);add(top,BorderLayout.NORTH);
        for(Component component:top.getComponents())if(component instanceof JComponent c)c.setAlignmentX(Component.LEFT_ALIGNMENT);
        preview.setEditable(false);preview.setLineWrap(true);preview.setWrapStyleWord(true);preview.setMargin(new Insets(16,16,16,16));preview.setText("코드를 조회하면 공유 일정이 여기에 표시됩니다.\n\n공유 참여자는 작성자의 진행 상황을 확인할 수 있습니다.\n로컬에 저장한 마지막 상태는 서버가 꺼져 있어도 조회할 수 있습니다.");add(new JScrollPane(preview));
        JPanel bottom=new JPanel(new FlowLayout(FlowLayout.LEFT));bottom.add(DashboardFrame.button("공유 상태 새로고침",()->frame.work("최신 상태 수신 중",frame.service.shareRefresh::execute,count->{lastRefresh.setText("최근 갱신: "+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));frame.message(count+"개 공유 일정 갱신 완료");})));bottom.add(lastRefresh);add(bottom,BorderLayout.SOUTH);
    }
    void categories(List<Category> cats){Object old=category.getSelectedItem();category.removeAllItems();for(Category c:cats)category.addItem(c);if(old instanceof Category c)for(Category n:cats)if(c.id().equals(n.id()))category.setSelectedItem(n);}
}
