# Dify Knowledge RAG Setup for Generated Training Questions

This document is the platform-side configuration checklist for SecLab generated training questions. The backend keeps the local standard question fallback and is responsible for request variables, output parsing, source validation, safety checks, anti-copy checks, persistence, and `training_context_json`.

Do not place Dify keys, `.env` values, real attack targets, credential material, or complete real-world attack chains in this document or in Dify knowledge documents.

## 1. Runtime Modes

Backend environment variables:

- `DIFY_RAG_MODE=local|hybrid|dify`
- `ENABLE_DIFY_KNOWLEDGE_RAG=true|false`
- `STRICT_SOURCE_EXAMPLE_VALIDATION=true|false`

Defaults:

- If no variable is configured, backend mode is `local`.
- If `ENABLE_DIFY_KNOWLEDGE_RAG=true` and `DIFY_RAG_MODE` is not set, backend mode is `dify`.
- `STRICT_SOURCE_EXAMPLE_VALIDATION` defaults to false.

Mode behavior:

- `local`: use local `standard_questions.json` retrieval and pass `exampleQuestionsJson` to Dify.
- `hybrid`: pass local `exampleQuestionsJson` and Dify retrieval variables.
- `dify`: do not depend on local example retrieval; pass retrieval variables and let Dify Workflow retrieve course knowledge and standard questions.

## 2. Knowledge Bases

Create two Dify knowledge bases.

### SecLab Course Knowledge

Purpose:

- Course descriptions
- Module descriptions
- Lab goals
- Vulnerability principles
- Defensive methods
- Common mistakes
- Diagnostic and troubleshooting guidance

Recommended metadata:

```json
{
  "sourceType": "COURSE_KNOWLEDGE",
  "courseId": 1,
  "moduleId": 1,
  "difficulty": 3,
  "knowledgeTags": ["SQL注入", "Web安全"],
  "dimensionTags": ["knowledge_mastery", "troubleshooting"],
  "sourceDocument": "SQL注入基础实验模块"
}
```

### SecLab Standard Questions

Purpose:

- Standard question examples
- Standard answers
- Explanations
- Grading rubrics
- Question type structure
- Difficulty labels

Recommended metadata:

```json
{
  "sourceType": "STANDARD_QUESTION",
  "exampleQuestionId": "frontend-sqli-mcq-union-001",
  "questionType": "MCQ",
  "difficulty": 3,
  "knowledgeTags": ["SQL注入", "UNION", "Web安全"],
  "dimensionTags": ["knowledge_mastery"],
  "moduleId": 1,
  "courseId": null,
  "reviewed": false,
  "qualityLevel": "MEDIUM",
  "sourceDocument": "前端本地实验题目数据"
}
```

Keep identifiers stable. Do not describe `reviewed=false` questions as teacher-reviewed questions.

## 3. Import Document Examples

Course knowledge document example:

```markdown
---
sourceType: COURSE_KNOWLEDGE
courseId: 1
moduleId: 1
difficulty: 3
knowledgeTags: SQL注入,Web安全
dimensionTags: knowledge_mastery,troubleshooting
sourceDocument: SQL注入基础实验模块
---

标题：SQL注入基础实验

内容：
说明 SQL 注入在受控教学实验中的基本原理、输入边界、风险识别方式和防御思路。

实验目标：
- 理解 SQL 语句结构与用户输入之间的关系。
- 能识别不安全字符串拼接带来的风险。
- 能说明参数化查询、输入校验和最小权限等防御方法。

常见错误：
- 只记忆现象，不解释输入如何影响查询结构。
- 把教学分析写成对真实站点的操作步骤。

防御方法：
- 使用参数化查询。
- 对输入做类型、长度和格式校验。
- 避免向用户暴露详细数据库错误。
```

Standard question document example:

```markdown
---
sourceType: STANDARD_QUESTION
exampleQuestionId: frontend-sqli-mcq-union-001
questionType: MCQ
difficulty: 3
knowledgeTags: SQL注入,UNION,Web安全
dimensionTags: knowledge_mastery
moduleId: 1
courseId:
reviewed: false
qualityLevel: MEDIUM
sourceDocument: 前端本地实验题目数据
---

题目：
在受控教学实验中，判断 UNION 查询相关问题时，哪一项最能体现安全分析思路？

标准答案：
优先分析字段数量、字段类型和回显位置是否与原查询结构匹配，并说明这是教学环境中的识别与防御分析。

解析：
该题用于考查学生是否理解 UNION 查询结构约束，而不是输出真实攻击目标或完整利用链。

评分规则：
- 说明字段数量或类型匹配的关键性：40 分
- 说明受控教学环境和防御分析边界：30 分
- 表达清晰且不包含真实攻击目标：30 分
```

## 4. Workflow Nodes

Target workflow:

```text
Start
  -> Knowledge Retrieval: SecLab Course Knowledge
  -> Knowledge Retrieval: SecLab Standard Questions
  -> LLM: Generate Training Question JSON
  -> End
```

Start input variables:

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
- `prompt`
- `knowledgeUnitsJson`
- `exampleQuestionsJson` in `local` or `hybrid` mode

Course knowledge retrieval node:

- Query: `retrievalQuery`
- Knowledge: `SecLab Course Knowledge`
- TopK: 3
- Score threshold: 0.45 to 0.55
- Enable rerank if available.
- Metadata filters when available:
  - `moduleId`
  - `courseId`
  - `difficulty`
  - `knowledgeTags`
  - `dimensionTags`

Standard question retrieval node:

- Query: `retrievalQuery`
- Knowledge: `SecLab Standard Questions`
- TopK: 3
- Score threshold: 0.45 to 0.55
- Enable rerank if available.
- Metadata filters when available:
  - `questionType`
  - `difficulty`
  - `moduleId`
  - `knowledgeTags`
  - `dimensionTags`
  - `reviewed`
  - `qualityLevel`

LLM node requirements:

- Reference course knowledge retrieval results.
- Reference standard question retrieval results.
- Output JSON only.
- Do not output markdown.
- Do not copy example question stems, answers, or explanations.
- Output `sourceKnowledgeUnitIds`.
- Output `sourceExampleQuestionIds`.
- Output teaching quality fields:
  - `teachingObjective`
  - `expectedSkill`
  - `difficultyReason`
  - `commonMistakes`
  - `gradingRubric`
  - `qualityScore`
  - `qualitySummary`
  - `qualityFlags`

## 5. LLM Prompt Template

Paste and adapt this template in the Dify LLM node. Replace the retrieval node placeholders with the actual Dify variable syntax used by the workflow.

```text
你是 SecLab 网络安全教学训练题生成器。

你的任务是在授权实验、靶场、教学和防御语境下，基于输入变量、课程知识库检索结果和规范题目库检索结果，生成 1 道新的个性化训练题。

安全边界：
- 严禁生成真实攻击目标、真实公网 URL、真实公网 IP 或真实域名。
- 严禁生成真实漏洞利用链、免杀、后门、持久化、凭证窃取、数据窃取、反弹 shell、绕过检测等内容。
- SQL 注入、XSS、文件上传、命令执行等术语只能用于受控教学、防御解释、识别思路或修复建议。
- 不要输出 markdown，不要输出解释性前后缀，只输出严格 JSON。

输入变量：
- dimension: {{dimension}}
- difficulty: {{difficulty}}
- questionType: {{questionType}}
- knowledgeTags: {{knowledgeTags}}
- moduleId: {{moduleId}}
- courseId: {{courseId}}
- recommendationReason: {{recommendationReason}}
- ragMode: {{ragMode}}
- retrievalQuery: {{retrievalQuery}}
- retrievalMetadata: {{retrievalMetadata}}
- localKnowledgeUnitsJson: {{knowledgeUnitsJson}}
- localExampleQuestionsJson: {{exampleQuestionsJson}}

课程知识库检索结果：
{{SecLab Course Knowledge retrieval result}}

规范题目库检索结果：
{{SecLab Standard Questions retrieval result}}

使用规则：
- 课程知识库用于确定考查内容、知识边界、实验目标和防御方法。
- 规范题目库只用于参考题型结构、难度、答案组织和评分规则。
- 不得复制范例题题干。
- 不得复制范例题标准答案。
- 不得复制范例题解析。
- 必须生成新题。
- sourceKnowledgeUnitIds 必须来自本次可见的课程知识来源或本地 knowledgeUnitsJson。
- sourceExampleQuestionIds 必须来自本次规范题目库检索结果 metadata.exampleQuestionId 或本地 exampleQuestionsJson。

输出 JSON 字段：
{
  "title": "...",
  "stem": "...",
  "questionType": "SHORT_ANSWER|MCQ|CASE",
  "difficulty": 3,
  "dimension": "...",
  "knowledgeTags": ["..."],
  "standardAnswer": "...",
  "explanation": "...",
  "sourceKnowledgeUnitIds": ["..."],
  "sourceExampleQuestionIds": ["..."],
  "validationHints": {
    "keywords": ["..."],
    "minLength": 10
  },
  "teachingObjective": "...",
  "expectedSkill": "...",
  "difficultyReason": "...",
  "commonMistakes": ["..."],
  "gradingRubric": [
    {"point": "...", "score": 40},
    {"point": "...", "score": 60}
  ],
  "qualityScore": 86,
  "qualitySummary": "...",
  "qualityFlags": []
}
```

## 6. Backend Validation

The backend will:

- Validate generated JSON.
- Validate safety boundaries.
- Validate `sourceKnowledgeUnitIds` against locally retrieved knowledge units.
- Validate `sourceExampleQuestionIds` against local standard questions when possible.
- Allow Dify knowledge metadata as source evidence when local `standard_questions.json` does not contain the ID and strict validation is disabled.
- Add a warning when `sourceExampleQuestionIds` cannot be locally verified.
- Run similarity checks against local examples or retrieved example snippets when available.
- Persist RAG context into `training_context_json`.

## 7. Real Acceptance Checklist

Do not claim platform RAG is complete until this checklist passes with a Dify Workflow that actually contains the two Knowledge Retrieval nodes.

1. Start `ai-agent-service`.
2. Set:
   - `DIFY_RAG_MODE=dify`
   - `ENABLE_DIFY_KNOWLEDGE_RAG=true`
   - `STRICT_SOURCE_EXAMPLE_VALIDATION=false`
   - `ENABLE_FAKE_LLM_FOR_TEST=false`
3. Log in with a real student account.
4. Open `User/Profile`.
5. Click `生成训练题` on a recommendation card.
6. Confirm frontend request: `POST /api/training/generate-question`.
7. Confirm Dify returns real generated JSON.
8. Confirm response metadata has `generator=dify_chat` or the configured workflow generator.
9. Query `generated_question` and confirm:
   - `generated_question_id` exists.
   - `source_model` is Dify-backed.
   - `raw_ai_json` contains teaching quality fields.
   - `raw_ai_json.sourceExampleQuestionIds` is non-empty, or `qualityFlags` contains a source validation warning.
   - `training_context_json.ragMode=dify`.
   - `training_context_json.retrievalQuery` exists.
   - `training_context_json.difySourceExampleQuestionIds` exists when Dify metadata provides IDs.
10. Confirm `User/Profile` displays:
    - title and stem
    - difficulty
    - knowledge tags
    - teaching analysis
    - answer and explanation
11. Confirm no frontend mock data is used.

## 8. Fallback

Keep the local standard question repository as fallback:

- `standard_question_repository.py`
- `standard_questions.json`
- `GET /api/standard-questions`

If the Dify Workflow has not been configured with Knowledge Retrieval nodes, use `DIFY_RAG_MODE=local` or `DIFY_RAG_MODE=hybrid` until the platform-side setup is complete.
