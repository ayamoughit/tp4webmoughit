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
        try {
            // The real path to the 'rag_documents' directory inside the deployed WAR file
            String webInfPath = FacesContext.getCurrentInstance().getExternalContext().getRealPath("/WEB-INF");
            documentsPath = Paths.get(webInfPath, "classes", "rag_documents");

            if (!Files.exists(documentsPath)) {
                // Fallback for development environment if the above path doesn't exist
                Path projectRoot = Paths.get(System.getProperty("user.dir"));
                documentsPath = projectRoot.resolve("src/main/resources/rag_documents");
            }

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
                // Log or handle the case where no documents are found
                System.out.println("No documents found in: " + documentsPath);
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
            // Re-throw the exception to make sure the error is visible
            throw new RuntimeException("Failed to load documents from: " + documentsPath, e);
        }
    }

    public ContentRetriever createRetriever() {
        return new EmbeddingStoreContentRetriever(embeddingStore, embeddingModel);
    }

    public Path getDocumentsPath() {
        return documentsPath;
    }
}