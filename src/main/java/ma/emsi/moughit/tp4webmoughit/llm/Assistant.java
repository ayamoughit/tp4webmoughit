package ma.emsi.moughit.tp4webmoughit.llm;

import dev.langchain4j.service.UserMessage;

public interface Assistant {
    String chat(@UserMessage String prompt);
}
