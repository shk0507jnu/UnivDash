package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC3: dedicated application controller. Owns the validation and workflow for this use case. */
public final class ChangeStatusUseCase {
    private final TaskRepository repository;
    private final ShareClient shares;
    public ChangeStatusUseCase(TaskRepository repository,ShareClient shares) {this.repository=repository;this.shares=shares;}
    /** Execute UC3; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public Progress execute(String id,boolean completed)throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            Task current=repository.find(id);if(current.subscriber())throw new IllegalArgumentException("공유 참여자는 읽기 전용입니다.");
            if(!current.shareCode().isEmpty())shares.update(current,completed);
            List<Task> tasks=new ArrayList<>();for(Task t:state.tasks())tasks.add(t.id().equals(id)?t.withStatus(completed):t);
            repository.commit(new State(state.categories(),tasks));return TaskService.progress(tasks);
        }
    }
}
