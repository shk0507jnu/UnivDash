package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** Shared transactional profile state. Use-case mutations synchronize on this repository. */
public final class TaskRepository {
    private final Store store;
    private volatile State state;
    public TaskRepository(Store store)throws IOException{this.store=store;state=store.load();}
    public State snapshot(){return state;}
    synchronized void commit(State next)throws IOException{if(next.tasks().size()>10000||next.categories().size()>10000)throw new IllegalArgumentException("프로필은 분류와 일정 각각 10,000개까지 저장할 수 있습니다.");
        store.save(next);state=next;}
    Task find(String id){return state.tasks().stream().filter(t->t.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("일정이 없습니다."));}
    void requireCategory(String id){if(state.categories().stream().noneMatch(c->c.id().equals(id)))throw new IllegalArgumentException("분류를 선택하세요.");}
    /** Auxiliary local removal/subscription cancellation, separate from the seven report use cases. */
    synchronized void deleteTask(String id)throws IOException{Task task=find(id);if(!task.shareCode().isEmpty()&&!task.subscriber())throw new IllegalArgumentException("공유 중인 작성자 일정은 삭제할 수 없습니다. 참여자는 구독을 해제할 수 있습니다.");
        commit(new State(state.categories(),state.tasks().stream().filter(t->!t.id().equals(id)).toList()));}
}
