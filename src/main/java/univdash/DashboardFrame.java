package univdash;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import static univdash.Models.*;

/** Swing view. UI changes run on the EDT; parsing, persistence and HTTP run in SwingWorker. */
public final class DashboardFrame extends JFrame {
    final TaskService service;
    final JTabbedPane tabs=new JTabbedPane();
    final DefaultListModel<Category> categoryModel=new DefaultListModel<>();
    final JList<Category> categoryList=new JList<>(categoryModel);
    final JLabel summary=new JLabel();
    final JLabel status=new JLabel("준비됨 · 모든 변경은 로컬에 자동 저장됩니다.");
    final JPanel graphs=new JPanel();
    final JTextField search=new JTextField(22);
    final JComboBox<String> filter=new JComboBox<>(new String[]{"전체 상태","미완료","완료"});
    final TaskTable taskModel=new TaskTable();
    final JTable table=new JTable(taskModel){
        @Override public String getToolTipText(java.awt.event.MouseEvent e){int row=rowAtPoint(e.getPoint()),col=columnAtPoint(e.getPoint());return row>=0&&col==6?taskModel.rows.get(row).sourceUrl():null;}
    };
    final ImportPanel importer;
    final SharingPanel sharing;
    private boolean busy;
    private static final Color BLUE=new Color(50,81,194);

    /** Construct the dashboard using a loaded profile. Call on the EDT. */
    public DashboardFrame(TaskService service,String server) {
        super("UnivDash · 대학생 일정 관리 · Beta "+AppInfo.version());this.service=service;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);setMinimumSize(new Dimension(1050,720));setSize(1240,850);
        JPanel root=new JPanel(new BorderLayout(16,16));root.setBorder(new EmptyBorder(20,22,14,22));setContentPane(root);
        JPanel header=new JPanel(new BorderLayout());JLabel brand=new JLabel("UnivDash");brand.setFont(brand.getFont().deriveFont(Font.BOLD,28));brand.setForeground(BLUE);
        header.add(brand,BorderLayout.WEST);header.add(new JLabel("BETA "+AppInfo.version()+"  /  과제 · 시험 · 프로젝트"),BorderLayout.EAST);root.add(header,BorderLayout.NORTH);
        JPanel sidebar=new JPanel(new BorderLayout(8,12));sidebar.setPreferredSize(new Dimension(185,400));sidebar.add(new JLabel("내 과목 / 프로젝트"),BorderLayout.NORTH);
        categoryList.setFixedCellHeight(40);categoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryList.setCellRenderer(new DefaultListCellRenderer(){@Override public Component getListCellRendererComponent(JList<?> l,Object value,int index,boolean selected,boolean focus){
            JLabel label=(JLabel)super.getListCellRendererComponent(l,value,index,selected,focus);Category c=(Category)value;
            label.setText("  "+c.name());label.setToolTipText(c.tags());if(!selected)label.setForeground(Color.decode(c.color()));return label;
        }});
        sidebar.add(new JScrollPane(categoryList));JPanel catButtons=new JPanel(new GridLayout(2,1,4,6));
        catButtons.add(button("+ 분류 추가",()->editCategory(null)));catButtons.add(button("선택 분류 편집",()->{Category c=categoryList.getSelectedValue();if(c!=null&&!c.id().equals("*"))editCategory(c);}));sidebar.add(catButtons,BorderLayout.SOUTH);root.add(sidebar,BorderLayout.WEST);
        importer=new ImportPanel(this);sharing=new SharingPanel(this,server);
        tabs.addTab("대시보드",dashboard());tabs.addTab("텍스트 가져오기",importer);tabs.addTab("코드 공유",sharing);root.add(tabs);
        status.setBorder(new EmptyBorder(8,0,0,0));root.add(status,BorderLayout.SOUTH);
        categoryList.addListSelectionListener(e->{if(!e.getValueIsAdjusting())renderTasks();});filter.addActionListener(e->renderTasks());
        search.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){renderTasks();}public void removeUpdate(DocumentEvent e){renderTasks();}public void changedUpdate(DocumentEvent e){renderTasks();}});
        refresh();setLocationRelativeTo(null);
    }
    private JPanel dashboard(){
        JPanel p=new JPanel(new BorderLayout(10,12));p.setBorder(new EmptyBorder(16,14,14,14));
        JPanel top=new JPanel(new BorderLayout(8,12));summary.setFont(summary.getFont().deriveFont(Font.BOLD,22));top.add(summary,BorderLayout.NORTH);
        graphs.setLayout(new BoxLayout(graphs,BoxLayout.Y_AXIS));JScrollPane gs=new JScrollPane(graphs);gs.setPreferredSize(new Dimension(650,125));top.add(gs);
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.LEFT,8,0));tools.add(new JLabel("검색"));tools.add(search);tools.add(filter);top.add(tools,BorderLayout.SOUTH);p.add(top,BorderLayout.NORTH);
        table.setRowHeight(38);table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);table.setShowVerticalLines(false);table.setGridColor(new Color(230,233,240));
        table.getTableHeader().setReorderingAllowed(false);table.getColumnModel().getColumn(0).setMaxWidth(50);table.getColumnModel().getColumn(1).setPreferredWidth(300);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.addMouseListener(new java.awt.event.MouseAdapter(){@Override public void mouseClicked(java.awt.event.MouseEvent e){int row=table.rowAtPoint(e.getPoint());if(row>=0&&table.columnAtPoint(e.getPoint())==6&&!taskModel.rows.get(row).sourceUrl().isEmpty())openSource(taskModel.rows.get(row));}});
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){@Override public Component getTableCellRendererComponent(JTable tab,Object value,boolean selected,boolean focus,int row,int col){
            Component c=super.getTableCellRendererComponent(tab,value,selected,focus,row,col);Task task=taskModel.rows.get(row);
            if(!selected){c.setBackground(row%2==0?Color.WHITE:new Color(247,249,253));c.setForeground(task.completed()?new Color(105,116,130):task.due()!=null&&task.due().isBefore(LocalDate.now())?new Color(173,49,49):new Color(32,42,60));}return c;
        }});p.add(new JScrollPane(table));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT));actions.add(button("+ 직접 입력",()->{tabs.setSelectedComponent(importer);importer.addBlank();}));
        actions.add(button("선택 일정 삭제 / 구독 해제",()->{List<String> ids=selectedIds();if(ids.size()!=1){message("삭제할 일정 하나를 선택하세요.");return;}if(JOptionPane.showConfirmDialog(this,"선택한 일정을 삭제할까요?","확인",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)work("삭제 중",()->{service.deleteTask(ids.get(0));return "삭제했습니다.";},this::message);}));
        actions.add(button("선택 일정 공유",()->tabs.setSelectedComponent(sharing)));actions.add(button("원문 열기",()->{int row=table.getSelectedRow();if(row<0){message("원문을 열 일정을 선택하세요.");return;}openSource(taskModel.rows.get(row));}));p.add(actions,BorderLayout.SOUTH);return p;
    }
    private void openSource(Task task){
        if(task.sourceUrl().isEmpty()){message("원문 링크가 없는 일정입니다.");return;}
        work("원문 여는 중",()->{if(!Desktop.isDesktopSupported()||!Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))throw new java.io.IOException("기본 브라우저를 사용할 수 없습니다. 가져오기 표의 원문 링크를 확인하세요.");Desktop.getDesktop().browse(java.net.URI.create(Links.validate(task.sourceUrl())));return "브라우저에서 LMS 원문을 열었습니다. 로그인이 필요할 수 있습니다.";},this::message);
    }
    static JButton button(String text,Runnable fn){JButton b=new JButton(text);b.addActionListener(e->fn.run());return b;}
    void message(String text){status.setText(text);}
    void error(Throwable error){Throwable e=error;while(e.getCause()!=null)e=e.getCause();String text=Objects.toString(e.getMessage(),e.getClass().getSimpleName());status.setText("오류 · "+text);JOptionPane.showMessageDialog(this,text,"처리하지 못했습니다",JOptionPane.ERROR_MESSAGE);}
    <T> void work(String label,Callable<T> action,Consumer<T> success){
        if(busy){message("진행 중인 작업이 끝난 뒤 다시 시도하세요.");return;}busy=true;message(label+"…");setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T,Void>(){
            protected T doInBackground()throws Exception{return action.call();}
            protected void done(){busy=false;setCursor(Cursor.getDefaultCursor());try{T result=get();refresh();success.accept(result);}catch(Exception e){error(e);}}
        }.execute();
    }
    void refresh(){
        Category selected=categoryList.getSelectedValue();String id=selected==null?"*":selected.id();State state=service.snapshot();
        categoryModel.clear();categoryModel.addElement(new Category("*","전체 일정","#334155",""));for(Category c:state.categories())categoryModel.addElement(c);
        int index=0;for(int i=0;i<categoryModel.size();i++)if(categoryModel.get(i).id().equals(id))index=i;categoryList.setSelectedIndex(index);
        importer.categories(state.categories());sharing.categories(state.categories());renderTasks();
    }
    private void renderTasks(){
        if(importer==null)return;State state=service.snapshot();Category selected=categoryList.getSelectedValue();String cat=selected==null?"*":selected.id();
        String query=search.getText().strip().toLowerCase(Locale.ROOT);
        List<Task> scope=state.tasks().stream().filter(t->cat.equals("*")||t.categoryId().equals(cat)).toList();
        Progress progress=TaskService.progress(scope);summary.setText("달성률 "+progress.percent()+"%   ·   "+progress.completed()+" / "+progress.total()+" 완료");
        taskModel.rows=service.priority.execute(scope.stream().filter(t->t.title().toLowerCase(Locale.ROOT).contains(query)).filter(t->filter.getSelectedIndex()==0||(filter.getSelectedIndex()==2)==t.completed()).toList());taskModel.fireTableDataChanged();
        graphs.removeAll();for(Category c:state.categories()){
            List<Task> items=state.tasks().stream().filter(t->t.categoryId().equals(c.id())).toList();Progress v=TaskService.progress(items);
            JPanel row=new JPanel(new BorderLayout(12,0));row.setBorder(new EmptyBorder(4,8,4,8));row.setMaximumSize(new Dimension(Integer.MAX_VALUE,35));
            JLabel name=new JLabel(c.name());name.setPreferredSize(new Dimension(150,24));row.add(name,BorderLayout.WEST);
            JProgressBar bar=new JProgressBar(0,100);bar.setValue(v.percent());bar.setString(v.completed()+" / "+v.total()+"  ("+v.percent()+"%)");bar.setStringPainted(true);bar.setForeground(Color.decode(c.color()));row.add(bar);graphs.add(row);
        }graphs.revalidate();graphs.repaint();
    }
    List<String> selectedIds(){List<String> ids=new ArrayList<>();for(int row:table.getSelectedRows())ids.add(taskModel.rows.get(row).id());return ids;}
    private void editCategory(Category c){
        JTextField name=new JTextField(c==null?"":c.name()),color=new JTextField(c==null?"#4768E8":c.color()),tags=new JTextField(c==null?"":c.tags());
        JPanel form=new JPanel(new GridLayout(0,1,4,5));for(Component x:new Component[]{new JLabel("이름"),name,new JLabel("색상 (#RRGGBB)"),color,new JLabel("태그 (쉼표로 구분)"),tags})form.add(x);
        if(JOptionPane.showConfirmDialog(this,form,c==null?"분류 추가":"분류 편집",JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){String n=name.getText(),rgb=color.getText(),t=tags.getText();work("분류 저장 중",()->service.categories.execute(c==null?null:c.id(),n,rgb,t),v->message("분류를 저장했습니다."));}
    }
    final class TaskTable extends AbstractTableModel {
        List<Task> rows=List.of();String[] columns={"완료","일정","과목","마감일","중요도","구분","원문"};
        public int getRowCount(){return rows.size();}public int getColumnCount(){return columns.length;}public String getColumnName(int c){return columns[c];}
        public Class<?> getColumnClass(int c){return c==0?Boolean.class:String.class;}
        public boolean isCellEditable(int r,int c){return c==0&&!busy&&!rows.get(r).subscriber();}
        public Object getValueAt(int r,int c){Task t=rows.get(r);return switch(c){case 0->t.completed();case 1->t.title();case 2->service.snapshot().categories().stream().filter(x->x.id().equals(t.categoryId())).map(Category::name).findFirst().orElse("");case 3->t.due()==null?"미지정":t.due().toString();case 4->priorityLabel(t.priority());case 5->t.shareCode().isEmpty()?"개인":t.subscriber()?"공유 · 읽기 전용":"공유 · 작성자";default->t.sourceUrl().isEmpty()?"":"원문 열기 ↗";};}
        public void setValueAt(Object value,int r,int c){Task task=rows.get(r);work("상태 저장 중",()->service.status.execute(task.id(),(Boolean)value),v->message("완료 상태와 달성률을 갱신했습니다."));}
    }
    static String priorityLabel(Priority p){return switch(p){case HIGH->"높음";case NORMAL->"보통";case LOW->"낮음";};}
    static Priority priority(String s){return switch(s){case "높음"->Priority.HIGH;case "낮음"->Priority.LOW;default->Priority.NORMAL;};}
}
