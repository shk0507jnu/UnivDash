package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC6: dedicated application controller. Owns the validation and workflow for this use case. */
public final class ImportSharedTasksUseCase {
    private final TaskRepository repository;
    private final ShareClient shares;
    public ImportSharedTasksUseCase(TaskRepository repository,ShareClient shares) {this.repository=repository;this.shares=shares;}
    /** Fetch a preview before explicit user confirmation. */
    public List<Task> preview(String code)throws IOException{return shares.fetch(code);}
    /** Execute UC6; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public ImportResult execute(String code,String categoryId)throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            repository.requireCategory(categoryId);code=ShareClient.code(code);List<Task> remote=shares.fetch(code);List<Task> tasks=new ArrayList<>(state.tasks());int added=0,dups=0;
            Set<String> keys=new HashSet<>();for(Task t:tasks)keys.add(t.shareCode()+"/"+t.remoteId());
            for(Task t:remote){if(!keys.add(code+"/"+t.id())){dups++;continue;}
            tasks.add(new Task(UUID.randomUUID().toString(),t.title(),categoryId,t.due(),t.priority(),t.completed(),t.createdAt(),code,t.id(),"",t.sourceUrl()));added++;
        }
        repository.commit(new State(state.categories(),tasks));return new ImportResult(added,dups);
        }
    }
}
