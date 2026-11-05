package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC7: dedicated application controller. Owns the validation and workflow for this use case. */
public final class RefreshSharedTasksUseCase {
    private final TaskRepository repository;
    private final ShareClient shares;
    public RefreshSharedTasksUseCase(TaskRepository repository,ShareClient shares) {this.repository=repository;this.shares=shares;}
    /** Execute UC7; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public int execute()throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            Map<String,Map<String,Task>> groups=new HashMap<>();
            for(Task t:state.tasks())if(!t.shareCode().isEmpty()&&!groups.containsKey(t.shareCode())){
            Map<String,Task> remote=new HashMap<>();for(Task r:shares.fetch(t.shareCode()))remote.put(r.id(),r);groups.put(t.shareCode(),remote);
        }
        List<Task> tasks=new ArrayList<>();int count=0;
        for(Task t:state.tasks()){
            if(t.shareCode().isEmpty()){tasks.add(t);continue;}
            Task r=groups.get(t.shareCode()).get(t.remoteId());if(r==null)throw new IOException("서버에서 공유 일정을 찾을 수 없습니다.");
            tasks.add(t.withStatus(r.completed()));count++;
        }
        repository.commit(new State(state.categories(),tasks));return count;
        }
    }
}
