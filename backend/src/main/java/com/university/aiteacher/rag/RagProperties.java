package com.university.aiteacher.rag;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.rag")
@Getter
@Setter
public class RagProperties {
    private int topK = 6;
    private double similarityThreshold = 0.55;
    private int chunkSize = 600;
    private int minChunkSizeChars = 100;
    private int minChunkLengthToEmbed = 20;
    private int maxNumChunks = 5000;
    private int conversationHistoryLimit = 12;
}
