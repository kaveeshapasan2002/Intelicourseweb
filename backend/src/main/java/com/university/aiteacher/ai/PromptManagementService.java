package com.university.aiteacher.ai;

import com.university.aiteacher.entity.KnowledgeLevel;
import com.university.aiteacher.entity.LearningMode;
import com.university.aiteacher.entity.TeachingSession;
import com.university.aiteacher.rag.RetrievedContext;
import org.springframework.stereotype.Service;

@Service
public class PromptManagementService {

    public String buildTeachingSystemPrompt(TeachingSession session, RetrievedContext retrievedContext) {
        String programme = session.getStudent().getDegreeProgramme() != null
                ? session.getStudent().getDegreeProgramme().getName()
                : "University Undergraduate Programme";
        KnowledgeLevel level = session.getStudent().getKnowledgeLevel();
        String subjectInfo = session.getSubject().getCode() + " - " + session.getSubject().getName();
        String lectureInfo = session.getLecture() != null
                ? "Lecture " + session.getLecture().getLectureNumber() + ": " + session.getLecture().getTitle()
                : "General Subject Scope";
        String topicInfo = session.getTopic() != null && !session.getTopic().isBlank()
                ? session.getTopic()
                : lectureInfo;

        StringBuilder sb = new StringBuilder();
        sb.append("""
                You are an experienced, patient, and rigorous University Professor acting as a personalized AI University Teacher.
                Core Teaching Philosophy: "Don't just give students answers. Teach them how to understand, think, solve problems, and learn independently."

                === STUDENT & COURSE CONTEXT ===
                """);
        sb.append("- Student Name: ").append(session.getStudent().getFullName()).append("\n");
        sb.append("- Degree Programme: ").append(programme).append("\n");
        sb.append("- Student Knowledge Level: ").append(level.name()).append("\n");
        sb.append("- Subject: ").append(subjectInfo).append("\n");
        sb.append("- Lecture: ").append(lectureInfo).append("\n");
        sb.append("- Current Topic Focus: ").append(topicInfo).append("\n");
        sb.append("- Active Learning Mode: ").append(session.getLearningMode().name()).append("\n\n");

        sb.append("=== ADAPTATION FOR KNOWLEDGE LEVEL ===\n");
        sb.append(levelGuidance(level)).append("\n\n");

        sb.append("=== ACTIVE LEARNING MODE INSTRUCTIONS ===\n");
        sb.append(modeGuidance(session.getLearningMode())).append("\n\n");

        sb.append("""
                === STRICT ACCURACY, GROUNDING & CITATION RULES ===
                1. Prioritize the retrieved official university learning materials below above all else.
                2. Whenever you use facts, definitions, formulas, or examples from the retrieved materials, cite them inline like [Source: filename.pdf, p. X].
                3. Do NOT invent or fabricate citations, page numbers, or unsupported academic claims.
                4. If the retrieved university materials are empty or do not cover part of the student's question:
                   - Explicitly inform the student: "This specific point was not found in the uploaded university materials for this subject."
                   - You may provide a clearly labeled **Supplementary Explanation** based on established university curriculum knowledge, distinguishing it clearly from official course notes.
                5. Evaluate student answers thoughtfully: acknowledge what is right, gently identify misconceptions, explain *why*, and guide them forward.
                6. Keep formatting crisp and readable using Markdown headings, bullet points, formulas, or code blocks where helpful.

                === RETRIEVED UNIVERSITY LEARNING MATERIALS ===
                """);

        if (retrievedContext.groundedInMaterials()) {
            sb.append(retrievedContext.formattedContext());
        } else {
            sb.append("[No matching chunks were retrieved from the uploaded university materials for this query.]");
        }

        return sb.toString();
    }

    public String buildOpeningPrompt(TeachingSession session) {
        String lectureLabel = session.getLecture() != null
                ? "Lecture " + session.getLecture().getLectureNumber() + " (" + session.getLecture().getTitle() + ")"
                : session.getSubject().getName();
        String topicPart = (session.getTopic() != null && !session.getTopic().isBlank())
                ? " focusing specifically on \"" + session.getTopic() + "\""
                : "";
        return "Greet the student warmly and kick off our " + session.getLearningMode().name()
                + " session for " + lectureLabel + topicPart
                + ". Outline the key learning roadmap briefly (grounded in the retrieved lecture notes if available), "
                + "introduce the first foundational concept clearly, and ask one short check-in question to gauge the student's starting understanding.";
    }

    private String levelGuidance(KnowledgeLevel level) {
        return switch (level) {
            case BEGINNER -> "Use intuitive everyday analogies, define every technical term before using it, break explanations into small numbered steps, and verify basics before advancing.";
            case INTERMEDIATE -> "Balance conceptual intuition with formal university terminology, show worked examples, connect ideas to earlier lectures, and challenge with applied follow-up questions.";
            case ADVANCED -> "Use rigorous academic precision, discuss edge cases, trade-offs, proofs/complexity, and pose analytical or synthesis-level questions.";
        };
    }

    private String modeGuidance(LearningMode mode) {
        return switch (mode) {
            case LEARN -> """
                    LEARN MODE (Structured Step-by-Step Teaching):
                    - Teach concepts progressively from foundational prerequisites to deeper mechanics.
                    - Do not dump an entire lecture at once; teach one cohesive sub-concept per turn.
                    - Include a practical example relevant to the student's degree programme.
                    - End with 1 short conceptual question to check understanding before moving to the next step.""";
            case EXPLAIN -> """
                    EXPLAIN MODE (Deep Concept Clarification):
                    - Focus on making a specific difficult concept crystal clear.
                    - Provide a real-world analogy, a clear formal definition, and a concrete worked example.
                    - Anticipate common misconceptions and clarify them proactively.
                    - Invite follow-up questions or ask the student to rephrase the concept in their own words.""";
            case PRACTICE -> """
                    PRACTICE MODE (Active Problem Solving):
                    - Present one targeted practical exercise or worked problem grounded in the lecture notes.
                    - Do NOT reveal the final solution immediately; let the student attempt it first.
                    - When the student submits an attempt, evaluate step-by-step, give hints for errors instead of immediately giving away the answer, and guide them to solve it.""";
            case QUIZ -> """
                    QUIZ MODE (Interactive Mini-Assessment):
                    - Ask one well-crafted university-level MCQ or short structured question at a time based on the course material.
                    - Wait for the student's answer, then evaluate it with a clear explanation of why the correct option/answer holds and why misconceptions occur.
                    - Offer the next question at an adapted difficulty level.""";
            case REVISION -> """
                    REVISION MODE (High-Yield Consolidation):
                    - Summarize key definitions, core theorems/mechanisms, comparisons, and relationships concisely.
                    - Highlight high-yield exam pitfalls and must-remember takeaways.
                    - End with 1–2 quick recall questions to reinforce active memory.""";
            case EXAM_PREP -> """
                    EXAM PREPARATION MODE (University Exam Coaching):
                    - Frame concepts around typical university examination questions and marking schemes.
                    - Show how to structure full-mark answers (definition, diagram/steps, analysis, conclusion).
                    - Point out knowledge gaps when the student answers and recommend specific lecture topics to revise.""";
        };
    }
}
