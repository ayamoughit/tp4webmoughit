package ma.emsi.moughit.tp4webmoughit.llm;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import java.io.Serializable;

@Dependent
public class LlmClient implements Serializable {

    private Assistant assistant;
    private ChatMemory chatMemory;

    @Inject
    private RagService ragService;

    public LlmClient() {
    }

    @PostConstruct
    public void init() {
        String geminiKey = System.getenv("GEMINI_KEY");
        if (geminiKey == null || geminiKey.isBlank()) {
            throw new IllegalStateException("The GEMINI_KEY environment variable is not set. Please set it to your Gemini API key.");
        }
        ChatModel model = GoogleAiGeminiChatModel.builder()
                .modelName("gemini-2.5-flash")
                .apiKey(geminiKey)
                .build();

        this.chatMemory = MessageWindowChatMemory.withMaxMessages(10);

        ContentRetriever contentRetriever = ragService.createRetriever();

        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory)
                .contentRetriever(contentRetriever)
                .build();
    }

    public String chat(String prompt) {
        if (this.assistant == null) {
            throw new IllegalStateException("LlmClient has not been initialized. Check @PostConstruct method.");
        }
        return this.assistant.chat(prompt);
    }
}
