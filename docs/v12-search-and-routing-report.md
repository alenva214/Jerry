# v12 web search and routing: host test report

This branch is not an Android build. It runs the Google ADK JVM runner and local test doubles for Gemma and OpenRouter. It has no live provider credentials, never sends a chat transcript, and doesn't perform phone effects. Run `mvn -B -f tests/v12-adk-host/pom.xml compile exec:java`.

## Provider choice

For general web search, use a user-configured [SearXNG](https://github.com/searxng/searxng) instance that enables [its JSON search API](https://docs.searxng.org/dev/search_api.html). The software is open source and uses no paid API in our adapter. Hosting or selected upstream engines may have their own costs and terms. Random public instances are not a supported default; their JSON endpoints are often disabled. This prototype requires opt-in and a configured HTTPS origin, and sends only the short stand-alone public search query. It returns links and short snippets as untrusted evidence; it never automatically opens result pages. A static pattern check does not establish that arbitrary text is public. Before app wiring, bind external lookup to explicitly public scope and test prompt/data isolation.

Wikipedia is a useful key-free encyclopedia source, not general web search. Brave's monthly credits require a card, so it is not part of the free-only adapter. The result should identify when web lookup was unavailable, never silently substitute an invented result.

## Matrix and counts

| Scenario | Parent calls | Simulated cloud calls | Expected visible result |
|---|---:|---:|---|
| Greeting, short factual question | 1 each | 0 | Local answer |
| Complex public question | 2 | 1 | Parent uses valid specialist result |
| Cloud disabled or private input | 1 each | 0 | Local answer |
| 429, timeout or no free model | 2 each | 1 | Parent falls back locally |
| Malformed, empty or tool-shaped specialist response | 2 each | 1 | Rejected; local fallback |
| Local verification specialist | 2 | 0 | One polished parent reply; no internal thought or child content |

The web fixtures cover opt-out, query encoding, unsafe endpoint syntax, obvious private inputs, oversized queries and responses, malformed JSON, invalid schema, no results, unsafe or duplicate links, source-count bounds, and removal of display markup. No live SearXNG deployment, TLS, provider latency or response quality was tested.

## Release tests still required

- One identical request through real voice transcript, mini chat and full chat. Include short questions, action-only requests, multi-step tasks, ambiguous commands, Malayalam/English code-switching, noisy speech and cancellation.
- Measure real Gemma routing accuracy, wrong escalations, specialist calls, completion rate and end-to-end latency by input type and complexity. These deterministic counts are baseline expectations, not benchmark results for the model.
- Test a configured SearXNG instance, status/JSON behavior, and live OpenRouter Free independently. Reject paid fallback, untrusted instructions in search results and proposals to run unapproved actions.
- Trigger screenshot denial, successful capture, timeout and cancellation on Android. Never send images to search or OpenRouter; verify native capture evidence before saying it succeeded.

## Context isolation fixture

A two-turn ADK session confirmed the parent receives its trusted instructions and previous local messages. The child received its own instructions and the scoped task text but not the sentinel from the parent's transcript. This verifies the fixture only, not a live cloud boundary. Upstream AgentTool can forward parent session state and artifacts, so runtime integration must keep sensitive data out of shared state and use a narrow explicit bridge for external models.
