package univdash;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static univdash.Models.*;

/** Editable, opt-in import preview. No scraped candidate is selected automatically. */
public final class ImportPanel extends JPanel {
    final DashboardFrame frame;
    final JTextArea source=new JTextArea(7,40);
    final JComboBox<Category> category=new JComboBox<>();
    final JSpinner year=new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(),1900,2199,1));
    final DefaultTableModel model=new DefaultTableModel(new String[]{"선택","제목","날짜 (YYYY-MM-DD)","중요도","확인 안내","근거 문장","원문 링크"},0){
        public Class<?> getColumnClass(int c){return c==0?Boolean.class:String.class;}
        public boolean isCellEditable(int r,int c){return c<4;}
    };
    final JTable table=new JTable(model){
        @Override public String getToolTipText(java.awt.event.MouseEvent e){
            int row=rowAtPoint(e.getPoint()),col=columnAtPoint(e.getPoint());
            return row<0||col<0?null:java.util.Objects.toString(getValueAt(row,col),"");
        }
    };
    /** Build the import form. */
    public ImportPanel(DashboardFrame frame){
        super(new BorderLayout(12,12));this.frame=frame;setBorder(new EmptyBorder(16,14,14,14));
        JPanel top=new JPanel(new BorderLayout(8,10));top.add(new JLabel("Ctrl+A → Ctrl+C → 아래에 Ctrl+V · LMS 달력은 링크 있는 일정만 추출합니다."),BorderLayout.NORTH);
        source.getActionMap().put(javax.swing.text.DefaultEditorKit.pasteAction,new AbstractAction(){
            public void actionPerformed(java.awt.event.ActionEvent e){try{source.replaceSelection(ClipboardText.read(Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null)));}catch(Exception ex){frame.error(ex);}}
        });
        source.setLineWrap(true);source.setWrapStyleWord(true);top.add(new JScrollPane(source));JPanel options=new JPanel(new FlowLayout(FlowLayout.LEFT));
        options.add(new JLabel("과목"));options.add(category);options.add(new JLabel("기준 연도"));year.setEditor(new JSpinner.NumberEditor(year,"#"));options.add(year);
        options.add(DashboardFrame.button("후보 분석",this::analyze));top.add(options,BorderLayout.SOUTH);add(top,BorderLayout.NORTH);
        table.setRowHeight(34);table.getTableHeader().setReorderingAllowed(false);table.getColumnModel().getColumn(0).setMaxWidth(45);table.getColumnModel().getColumn(1).setPreferredWidth(230);table.getColumnModel().getColumn(4).setPreferredWidth(235);
        table.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(new JComboBox<>(new String[]{"높음","보통","낮음"})));
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);for(int i=1;i<7;i++)table.getColumnModel().getColumn(i).setPreferredWidth(new int[]{0,210,140,75,300,310,380}[i]);add(new JScrollPane(table));
        JPanel bottom=new JPanel(new BorderLayout(6,10));bottom.add(new JLabel("제목·날짜를 검토한 뒤 체크하세요. 날짜를 비우면 마감 미지정으로 저장됩니다."),BorderLayout.NORTH);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.LEFT));buttons.add(DashboardFrame.button("+ 직접 행 추가",this::addBlank));buttons.add(DashboardFrame.button("모두 선택",()->{stopEditing();for(int i=0;i<model.getRowCount();i++)model.setValueAt(true,i,0);}));buttons.add(DashboardFrame.button("선택 일정 저장",this::save));bottom.add(buttons);add(bottom,BorderLayout.SOUTH);
    }
    void categories(List<Category> cats){Object old=category.getSelectedItem();category.removeAllItems();for(Category c:cats)category.addItem(c);if(old instanceof Category c)for(Category n:cats)if(c.id().equals(n.id()))category.setSelectedItem(n);}
    void analyze(){String text=source.getText();int y=(Integer)year.getValue();frame.work("날짜 후보 분석 중",()->frame.service.registration.analyze(text,y),rows->{model.setRowCount(0);for(Candidate c:rows)model.addRow(new Object[]{false,c.title(),c.date(),DashboardFrame.priorityLabel(c.priority()),c.warning(),c.evidence(),c.sourceUrl()});frame.message(rows.isEmpty()?"등록할 후보가 없습니다. 달력 전체를 복사하거나 직접 행을 추가하세요.":rows.size()+"개 후보 · 날짜와 제목을 검토하고 선택하세요.");});}
    void addBlank(){model.addRow(new Object[]{true,"","","보통","직접 입력","",""});}
    private void stopEditing(){if(table.isEditing())table.getCellEditor().stopCellEditing();}
    void save(){stopEditing();Category cat=(Category)category.getSelectedItem();if(cat==null)return;List<Candidate> selected=new ArrayList<>();
        for(int r=0;r<model.getRowCount();r++)if(Boolean.TRUE.equals(model.getValueAt(r,0)))selected.add(new Candidate(value(r,1),value(r,2),DashboardFrame.priority(value(r,3)),value(r,5),value(r,4),value(r,6)));
        frame.work("선택 일정 저장 중",()->frame.service.registration.execute(cat.id(),selected),result->{model.setRowCount(0);frame.tabs.setSelectedIndex(0);frame.message(result.added()+"개 등록 / "+result.duplicates()+"개 중복 제외");});
    }
    private String value(int r,int c){return java.util.Objects.toString(model.getValueAt(r,c),"");}
}
