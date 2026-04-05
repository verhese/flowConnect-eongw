# EONGW Workspace Customizations Guide

This document explains all the workspace customizations created for the EONGW project and how to use them effectively.

## Overview

The workspace includes four types of customizations:

1. **Workspace Instructions** (`.github/copilot-instructions.md`) - Project-wide guidelines
2. **File-Specific Instructions** (`.github/instructions/`) - Context-aware patterns
3. **Reusable Prompts** (`.github/prompts/`) - On-demand task templates
4. **Hooks** (`.github/hooks/`) - Lifecycle automation

## 1. Workspace Instructions (`.github/copilot-instructions.md`)

**What it does**: Provides general project context applied to all chat requests.

**Covers**:
- Code style and conventions
- Architecture overview
- Build and test commands
- Project-specific conventions (OAuth2, callbacks, constraints)
- Critical gotchas
- Documentation map
- Extension patterns

**How to use**: This is automatically loaded—no special action needed. If you're getting unhelpful responses, check if this file reflects current practices.

**Example situations where it helps**:
- You ask "how should I implement a validator?" → Gets guidelines from this file
- Code generation includes correct error handling patterns
- Build/test commands are known without needing to ask

---

## 2. File-Specific Instructions (`.github/instructions/`)

### `EongwChannel.instructions.md`

**When it applies**: Automatically loaded when editing `EongwChannel.java`

**Covers**:
- Connection lifecycle (construction → connect → operations)
- Token refresh pattern (with code example)
- Operation implementation template
- Callback URL validation
- Interface implementation checklist
- Logging best practices
- Error handling pattern

**How to use**:
1. Open `src/main/java/com/flow/connect/eongw/EongwChannel.java`
2. Make changes to the file
3. The instruction guidelines automatically apply to your edits
4. Ask questions about connection lifecycle, token handling, etc.

**Example prompts to test**:
```
"How should I implement token refresh in EongwChannel?"
→ Returns the exact pattern from this file

"I'm adding a new operation method. What's the template?"
→ Shows operation implementation pattern with error handling

"What's the lifecycle for connecting to EONGW?"
→ Details connection stages and validation steps
```

---

## 3. Reusable Prompts (`.github/prompts/`)

Prompts appear as `/` commands in VS Code chat. Type `/` in chat to see available prompts.

### `test-eongw.prompt.md`

**Purpose**: Run and analyze EONGW unit tests

**Invocation**: Type `/test-eongw all` or `/test-eongw EongwChannelTest`

**What it provides**:
- Test commands (all, specific class, with coverage)
- Available test classes
- Common issues and solutions
- Test analytics guidance

**Example usage**:
```
/test-eongw all
→ Runs all tests and summarizes results

/test-eongw EongwChannelTest
→ Runs just the EongwChannelTest class

/test-eongw
→ Prompts for test type to run
```

### `add-message-type.prompt.md`

**Purpose**: Add support for a new customs message type

**Invocation**: Type `/add-message-type CC015C NCTS`

**What it provides**:
- Steps to add message type support
- MessageBuilder extension pattern
- Channel handling updates
- Test case template
- Documentation updates
- Validation checklist

**Example usage**:
```
/add-message-type CC015C NCTS
→ Guides through adding new NCTS message type

/add-message-type IE001 IDMS
→ Guides through adding new IDMS message type

/add-message-type
→ Prompts for message type code and system
```

### `add-validator.prompt.md`

**Purpose**: Add new validation rules to the channel

**Invocation**: Type `/add-validator callback-url` or just `/add-validator`

**What it provides**:
- Steps to define constraints
- Validation logic template
- Integration into entry points
- Comprehensive test patterns
- Documentation updates
- Best practices

**Example usage**:
```
/add-validator callback-url
→ Guides adding new callback URL validation rule

/add-validator system-name
→ Guides adding new system name constraint

/add-validator message-size
→ Guides adding new message size constraint
```

### `implement-operation.prompt.md`

**Purpose**: Implement a new CommunicationChannel operation

**Invocation**: Type `/implement-operation BATCH_PUSH` or `/implement-operation Subscription`

**What it provides**:
- Steps to define the operation
- Implementation template in EongwChannel
- Operation support check update
- Public wrapper creation (optional)
- Test template
- Logging and error handling
- Documentation template
- Result mapping guidelines

**Example usage**:
```
/implement-operation BATCH_PUSH
→ Guides implementing batch push operation

/implement-operation SUBSCRIBE
→ Guides implementing subscription operation

/implement-operation
→ Prompts for operation name and description
```

---

## 4. Hooks (`.github/hooks/format-and-validate.json`)

**What it does**: Runs deterministic validation at specific lifecycle points

**Current hooks**:
- `SessionStart`: Welcome message when starting new agent session
- `PreToolUse`: Pre-validation message before tool execution

**Future enhancements** (when ready):
- `PreToolUse`: Could enforce code formatting checks
- `PostToolUse`: Could validate build after file changes
- `SessionEnd`: Could summarize changes made

**How to use**: Hooks are automatic—you'll see their output in the chat.

---

## Quick Reference: When to Use Each Customization

| Situation | Use This | How |
|-----------|----------|-----|
| "What are the code conventions?" | `.github/copilot-instructions.md` | Auto-loaded always |
| "How do I implement token refresh?" | `EongwChannel.instructions.md` | Auto-loaded when editing EongwChannel.java |
| "Run the tests" | `/test-eongw` | Type slash-command in chat |
| "Add support for message type X" | `/add-message-type` | Type slash-command with type code |
| "Add new validation rule" | `/add-validator` | Type slash-command with constraint type |
| "Implement new operation" | `/implement-operation` | Type slash-command with operation name |
| "I need to know build steps" | `.github/copilot-instructions.md` | Auto-loaded, includes build section |

---

## Testing the Customizations

### Test 1: Workspace Instructions
```
Prompt: "What are the performance guidelines for EONGW?"
Expected: Gets max 3 threads, token caching, pull rate limits from main instructions
```

### Test 2: File-Specific Instructions
```
1. Open EongwChannel.java
2. Prompt: "Show me the token refresh pattern"
Expected: Gets detailed template from EongwChannel.instructions.md
```

### Test 3: Test Prompt
```
1. Type: /test-eongw all
2. Expected: Lists available test classes and commands
```

### Test 4: Add Message Type Prompt
```
1. Type: /add-message-type CC015C NCTS
2. Expected: Gets step-by-step guide for adding message type
3. Follow steps to verify pattern works
```

### Test 5: Add Validator Prompt
```
1. Type: /add-validator callback-url
2. Expected: Gets step-by-step guide for validations
3. Follow steps to understand constraint definition pattern
```

### Test 6: Implement Operation Prompt
```
1. Type: /implement-operation BATCH_PUSH
2. Expected: Gets step-by-step guide including template
3. Review template against existing doPush() pattern
```

---

## File Structure

```
.github/
├── copilot-instructions.md
│   Main workspace guidelines (always loaded)
│
├── instructions/
│   └── EongwChannel.instructions.md
│       Auto-loaded when editing EongwChannel.java
│
├── prompts/
│   ├── test-eongw.prompt.md              (/test-eongw)
│   ├── add-message-type.prompt.md        (/add-message-type)
│   ├── add-validator.prompt.md           (/add-validator)
│   └── implement-operation.prompt.md     (/implement-operation)
│
└── hooks/
    └── format-and-validate.json
        Lifecycle hooks (SessionStart, PreToolUse)
```

---

## Best Practices

### For Using Instructions
1. Check the file-specific instruction when editing major components
2. Reference workspace guidelines when questioning conventions
3. Link back to relevant docs in chat for additional context
4. Keep instructions focused and minimal

### For Using Prompts
1. Use prompts for common, repetitive tasks
2. Include parameters when known (`/add-message-type CC015C NCTS`)
3. Omit parameters for guided discovery (`/add-message-type`)
4. Check prompt results before committing

### For Maintaining Customizations
1. Update instructions when conventions change
2. Add new prompts for recurring tasks
3. Keep descriptions keyword-rich for discoverability
4. Link to documentation instead of duplicating content
5. Test customizations quarterly for relevance

---

## Troubleshooting

### File instructions not appearing
- Verify `applyTo` glob pattern matches your file
- Check YAML frontmatter syntax (no tabs, quoted special chars)
- Ensure file exists at correct path: `.github/instructions/`

### Prompts not appearing in `/` menu
- Check `description` field is present and descriptive
- Verify file is named `*.prompt.md` in `.github/prompts/`
- Restart VS Code if using older version

### Hooks not running
- Check JSON syntax in `.github/hooks/`
- Verify hook events are valid (SessionStart, PreToolUse, etc.)
- Check timeout isn't too low
- Review platform-specific overrides (windows, linux, osx)

---

## Contributing New Customizations

### Adding a new prompt
1. Create `*.prompt.md` in `.github/prompts/`
2. Include YAML frontmatter with `description` and `argument-hint`
3. Write the prompt task description
4. Test by typing `/` in chat
5. Update this guide

### Adding a new instruction file
1. Create `*.instructions.md` in `.github/instructions/`
2. Include YAML frontmatter with `description` and `applyTo`
3. Write the instruction guidelines
4. Test by editing matching files
5. Update this guide

### Adding a new hook
1. Edit `.github/hooks/format-and-validate.json`
2. Add hook event with command and timeout
3. Test by starting new session or triggering event
4. Update this guide

---

## References

- **Main Workspace Instructions**: [.github/copilot-instructions.md](../.github/copilot-instructions.md)
- **File Instructions**: [.github/instructions/EongwChannel.instructions.md](../.github/instructions/EongwChannel.instructions.md)
- **Prompts**: See [.github/prompts/](../.github/prompts/) directory
- **Official Documentation**:
  - [VS Code Custom Instructions](https://code.visualstudio.com/docs/copilot/customization/custom-instructions)
  - [Agent Customization Skill](./agent-customization/SKILL.md)

---

**Last Updated**: April 5, 2026  
**Status**: Complete with all customizations active
