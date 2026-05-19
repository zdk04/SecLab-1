# Dify Knowledge RAG Setup for Generated Training Questions

This document describes the minimal Dify Workflow setup for generated training questions. The local service keeps the existing standard question fallback and only passes retrieval variables, validates the final output, performs safety checks, checks for copied example questions, and persists the result.

## 1. Runtime Modes

The backend reads these optional environment variables:

- `DIFY_RAG_MODE=local|hybrid|dify`
- `ENABLE_DIFY_KNOWLEDGE_RAG=true|false`
- `STRICT_SOURCE_EXAMPLE_VALIDATION=true|false`

Defaults:

- If no variable is configured, the backend uses `local`.
- If `ENABLE_DIFY_KNOWLEDGE_RAG=true` and `DIFY_RAG_MODE` is not set, the backend uses `dify`.
- `STRICT_SOURCE_EXAMPLE_VALIDATION` defaults to false.

Mode behavior:

- `local`: use local `standard_questions.json` retrieval and pass `exampleQuestionsJson` to Dify.
- `hybrid`: pass local `exampleQuestionsJson` and also pass retrieval variables so the Dify Workflow can use Knowledge Retrieval nodes.
- `dify`: do not depend on local example retrieval; pass retrieval variables and let Dify retrieve course knowledge and standard question examples.

## 2. Knowledge Bases

Create two Dify knowledge bases:

1. Course knowledge base
   - Course descriptions
   - Module descriptions
   - Knowledge points
   - Lab task explanations
   - Defensive and diagnostic guidance

2. Standard question knowledge base
   - Teacher-defined questions
   - Reviewed seed questions
   - Standard exercise examples
   - Document-derived exercises with traceable source documents

Do not upload secrets, real attack targets, credential material, or complete real-world attack chains.

## 3. Recommended Metadata

Add metadata to every uploaded standard question document or segment:

```json
{
  "sourceType": "standard_question_bank",
  "moduleId": 1,
  "courseId": null,
  "difficulty": 3,
  "questionType": "SHORT_ANSWER",
  "knowledgeTags": ["SQL注入", "Web安全"],
  "dimensionTags": ["knowledge_mastery"],
  "exampleQuestionId": "teacher-sqli-short-001",
  "reviewed": true,
  "qualityLevel": "HIGH"
}
```

For course knowledge, use the same `moduleId`, `courseId`, and `knowledgeTags` fields where possible. Keep identifiers stable because the backend validates returned source IDs.

## 4. Workflow Nodes

In the Dify Workflow:

1. Receive backend inputs:
   - `dimension`
   - `difficulty`
   - `questionType`
   - `question_type`
   - `knowledgeTags`
   - `knowledge_tags`
   - `moduleId`
   - `courseId`
   - `recommendationReason`
   - `ragMode`
   - `retrievalQuery`
   - `retrievalMetadata`
   - `knowledgeUnitsJson`
   - `exampleQuestionsJson` in `local` or `hybrid` mode

2. Add a Knowledge Retrieval node for the course knowledge base.
   - Query: `retrievalQuery`
   - TopK: 3
   - Score threshold: 0.45 to 0.5
   - Use metadata filters for `moduleId`, `courseId`, `knowledgeTags`, and `difficulty` when available.

3. Add a Knowledge Retrieval node for the standard question knowledge base.
   - Query: `retrievalQuery`
   - TopK: 3
   - Score threshold: 0.45 to 0.5
   - Prefer `reviewed=true` and `qualityLevel=HIGH`.
   - Use metadata filters for `questionType`, `difficulty`, `moduleId`, `courseId`, and `knowledgeTags`.

4. Enable rerank if a rerank model is available.

5. Pass both retrieval results into the LLM node system prompt.

## 5. LLM Prompt Requirements

The LLM node must:

- Output JSON only.
- Keep all existing generated question fields.
- Include teaching quality fields:
  - `teachingObjective`
  - `expectedSkill`
  - `difficultyReason`
  - `commonMistakes`
  - `gradingRubric`
  - `qualityScore`
  - `qualitySummary`
  - `qualityFlags`
- Include `sourceKnowledgeUnitIds`.
- Include `sourceExampleQuestionIds`.
- Use standard questions only as style, structure, difficulty, answer organization, and grading rubric references.
- Never copy example question stems, answers, or explanations.
- Never output real attack targets, credential theft, persistence, backdoors, evasion instructions, or complete real-world attack chains.

## 6. Backend Validation

The backend will:

- Validate the generated JSON.
- Validate safety boundaries.
- Validate `sourceKnowledgeUnitIds` against local retrieved knowledge units.
- Validate `sourceExampleQuestionIds` against local standard questions when possible.
- Allow Dify knowledge metadata as source evidence when local `standard_questions.json` does not contain the ID and strict validation is disabled.
- Add a warning when `sourceExampleQuestionIds` cannot be locally verified.
- Run similarity checks against local examples or retrieved example snippets when available.
- Persist RAG context into `training_context_json`.

## 7. Fallback

Keep the local standard question repository as fallback:

- `standard_question_repository.py`
- `standard_questions.json`
- `GET /api/standard-questions`

If the Dify Workflow has not been configured with Knowledge Retrieval nodes, use `DIFY_RAG_MODE=local` or `DIFY_RAG_MODE=hybrid` until the platform-side setup is complete.
