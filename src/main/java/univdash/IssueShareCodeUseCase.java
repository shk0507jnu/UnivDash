package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC5: dedicated application controller. Owns the validation and workflow for this use case. */
public final class IssueShareCodeUseCase {
    private final TaskRepository repository;
    private final ShareClient shares;
    public IssueShareCodeUseCase(TaskRepository repository,ShareClient shares) {this.repository=repository;this.shares=shares;}
    /** Execute UC5; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public String execute(List<String> ids)throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            if(ids.isEmpty())throw new IllegalArgumentException("공유할 일정을 선택하세요.");
            List<Task> selected=ids.stream().distinct().map(repository::find).toList();
            if(selected.stream().anyMatch(t->!t.shareCode().isEmpty()))throw new IllegalArgumentException("이미 공유된 일정은 다시 발급할 수 없습니다.");
            ShareClient.Issued issued=shares.issue(selected);Set<String> set=new HashSet<>(ids);
            List<Task> tasks=state.tasks().stream().map(t->set.contains(t.id())?t.linked(issued.code(),t.id(),issued.token()):t).toList();
            repository.commit(new State(state.categories(),tasks));return issued.code();
        }
    }
}
