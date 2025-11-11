package ma.emsi.moughit.tp4webmoughit.llm;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.context.FacesContext;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;


@ApplicationScoped
public class RagService {

    private EmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();
    private EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
    private Path documentsPath;

    @PostConstruct
    public void init() {
        String realPath = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/");
        documentsPath = Paths.get(realPath, "resources", "rag_documents");
        try {
            if (!Files.exists(documentsPath)) {
                Files.createDirectories(documentsPath);
            }
            updateEmbeddings();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void updateEmbeddings() {
        try {
            List<Document> documents = FileSystemDocumentLoader.loadDocuments(documentsPath, new ApachePdfBoxDocumentParser());
            if (documents.isEmpty()) {
                return;
            }
            // Clear the existing embeddings
            // This is not the most efficient way, but it's simple for this example
            embeddingStore = new InMemoryEmbeddingStore<>();

            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    .documentSplitter(DocumentSplitters.recursive(300, 0))
                    .embeddingModel(embeddingModel)
                    .embeddingStore(embeddingStore)
                    .build();
            ingestor.ingest(documents);
        } catch (UncheckedIOException e) {
            // Ignore if the directory does not exist or other IO errors
        }
    }

    public ContentRetriever createRetriever() {
        return new EmbeddingStoreContentRetriever(embeddingStore, embeddingModel);
    }

    public Path getDocumentsPath() {
        return documentsPath;
    }
}