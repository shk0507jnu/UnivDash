package univdash;

import java.io.IOException;
import java.time.*;
import java.util.*;
import static univdash.Models.*;
import static univdash.InputValidation.*;

/** UC2: dedicated application controller. Owns the validation and workflow for this use case. */
public final class RegisterTasksUseCase {
    private final TaskRepository repository;
    private final TextParser parser=new TextParser();
    public RegisterTasksUseCase(TaskRepository repository) {this.repository=repository;}
    /** Analyze without persisting; returns editable candidates and warnings. */
    public List<Candidate> analyze(String text,int year){return parser.analyze(text,year);}
    /** Execute UC2; persist the complete result before publishing a new snapshot.
     * @throws IOException if storage or sharing fails
     * @throws IllegalArgumentException if input or permissions are invalid
     */
    public ImportResult execute(String categoryId,List<Candidate> selected)throws IOException {
        synchronized(repository) {
            State state=repository.snapshot();
            repository.requireCategory(categoryId);if(selected.isEmpty())throw new IllegalArgumentException("저장할 후보를 선택하세요.");
            if(selected.size()>500)throw new IllegalArgumentException("한 번에 500개까지 저장할 수 있습니다.");
            List<Task> tasks=new ArrayList<>(state.tasks());Set<String> keys=new HashSet<>();Set<String> links=new HashSet<>();for(Task t:tasks){keys.add(key(t.title(),t.due(),t.categoryId()));if(!t.sourceUrl().isEmpty())links.add(t.sourceUrl());}
            int added=0,duplicates=0;long now=System.currentTimeMillis();
            for(Candidate c:selected){String title=clean(c.title(),150,"일정 제목");LocalDate due=parseDate(c.date());
            if(c.priority()==null)throw new IllegalArgumentException("중요도를 선택하세요.");
            String url=Links.validate(c.sourceUrl());String entry=key(title,due,categoryId);
            if(keys.contains(entry)||!url.isEmpty()&&links.contains(url)){duplicates++;continue;}
            keys.add(entry);if(!url.isEmpty())links.add(url);
            tasks.add(new Task(UUID.randomUUID().toString(),title,categoryId,due,c.priority(),false,now+added,"","","",url));added++;
        }
        repository.commit(new State(state.categories(),tasks));return new ImportResult(added,duplicates);
        }
    }
}
