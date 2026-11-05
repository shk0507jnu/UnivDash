package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** Composition facade. Each report use case delegates to exactly one dedicated controller. */
public final class TaskService {
    private final TaskRepository repository;
    public final ManageCategoriesUseCase categories;
    public final RegisterTasksUseCase registration;
    public final ChangeStatusUseCase status;
    public final ViewPriorityUseCase priority;
    public final IssueShareCodeUseCase shareIssue;
    public final ImportSharedTasksUseCase shareImport;
    public final RefreshSharedTasksUseCase shareRefresh;
    /** Wire all seven use-case controllers to the same profile. */
    public TaskService(Store store,ShareClient shares)throws IOException {
        repository=new TaskRepository(store);
        categories=new ManageCategoriesUseCase(repository);
        registration=new RegisterTasksUseCase(repository);
        status=new ChangeStatusUseCase(repository,shares);
        priority=new ViewPriorityUseCase();
        shareIssue=new IssueShareCodeUseCase(repository,shares);
        shareImport=new ImportSharedTasksUseCase(repository,shares);
        shareRefresh=new RefreshSharedTasksUseCase(repository,shares);
    }
    public State snapshot(){return repository.snapshot();}
    public Category saveCategory(String id,String name,String color,String tags)throws IOException{return categories.execute(id,name,color,tags);}
    public List<Candidate> analyze(String text,int year){return registration.analyze(text,year);}
    public ImportResult collectTasks(String categoryId,List<Candidate> selected)throws IOException{return registration.execute(categoryId,selected);}
    public Progress updateTaskStatus(String id,boolean completed)throws IOException{return status.execute(id,completed);}
    public void deleteTask(String id)throws IOException{repository.deleteTask(id);}
    public static List<Task> rankTasks(List<Task> tasks){return new ViewPriorityUseCase().execute(tasks);}
    public static Progress progress(List<Task> tasks){return new Progress(tasks.size(),(int)tasks.stream().filter(Task::completed).count());}
    public String issueShare(List<String> ids)throws IOException{return shareIssue.execute(ids);}
    public List<Task> previewShare(String code)throws IOException{return shareImport.preview(code);}
    public ImportResult importShare(String code,String categoryId)throws IOException{return shareImport.execute(code,categoryId);}
    public int refreshShares()throws IOException{return shareRefresh.execute();}
}
