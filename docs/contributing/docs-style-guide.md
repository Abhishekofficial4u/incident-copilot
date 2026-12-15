# Documentation style guide

- **Lead with the point.** The first sentence of a page or section says what it is or what you
  will be able to do.
- **Short and plain.** Sentences under 25 words, paragraphs of three sentences or fewer.
- **Tables for facts** that compare items (endpoints, config keys, ports). **Numbered lists** for
  steps. **Diagrams** (Mermaid, in the Markdown) for structure and flow.
- **Real values**, not placeholders, where possible: actual ports, defaults, file names.
- **Link, don't repeat.** One fact lives in one place; other pages link to it.
- **Code blocks** have a language tag and commands a reader can paste.
- **Diagrams are code** (Mermaid), so they change in the same pull request as the code.
- **Generated reference** (API, events, data dictionary) is never edited by hand.
- **Preview** with `mkdocs serve`; `mkdocs build --strict` must pass.
