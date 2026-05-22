# autoBambda

Generate [Bambda](https://portswigger.net/burp/documentation/desktop/scanning/audit-checks#bambda-scan-checks) custom scan checks for Burp Suite Professional using AI. Describe a vulnerability class in plain English and get a tested, packaged `.bambda` file ready to import.

## Requirements

- [Claude Code](https://docs.anthropic.com/en/docs/claude-code) (CLI, desktop app, or IDE extension)
- Java 21+
- Bash

## Setup

Clone the repo and open it in Claude Code:

```bash
git clone <repo-url> && cd autoBambda
claude
```

The included `.claude/settings.json` configures the model and permissions automatically. No additional setup is needed.

## Usage

Once inside Claude Code, describe the vulnerability you want to detect. Be as specific or as general as you like:

```
Create a passive bambda that detects missing HSTS headers on HTTPS responses.
```

```
Write an active check that tests for blind SQL injection using time-based payloads.
```

```
Build a collaborator check for out-of-band SSRF via the Referer header.
```

Claude will:

1. Write the raw Java snippet to `bambdas/`
2. Validate it compiles against the Montoya API
3. Create test HTTP request/response fixtures in `bambdas/test-data/`
4. Run the bambda against those fixtures, including false positive cases
5. Package it into a `.bambda` file in `bambdas/packaged/`
6. Commit each step

### Prompting Tips

- **Name the vulnerability class** rather than describing low-level code. "Detect CORS misconfigurations that allow credentialed cross-origin requests" is better than "check if the Access-Control-Allow-Origin header reflects the Origin header."
- **Specify passive or active** if you have a preference. Otherwise Claude will choose based on whether the check needs to send requests.
- **Mention severity** if you disagree with the default. "This should be HIGH, not MEDIUM."
- **Ask for changes** after the initial bambda is created. "Also detect Content-Security-Policy-Report-Only as a weaker alternative" or "Tighten the false positive logic."
- **Request bulk generation.** "Create passive bambdas for all missing security headers: HSTS, CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy, Permissions-Policy."

### Importing into Burp Suite

1. Open Burp Suite Professional
2. Go to **Extensions > Bambda scan checks**
3. Click **Import** and select the `.bambda` file from `bambdas/packaged/`

## Project Structure

```
bambdas/                  Raw Java scan check snippets
bambdas/test-data/        HTTP fixtures for testing (created per-bambda)
bambdas/packaged/         Packaged .bambda files for Burp import
test-harness/             Stub Montoya API for testing outside Burp
validate.sh               Compile-time validation
test-bambda.sh            Runtime testing with assertions
package-bambda.sh         Package into .bambda YAML
run-tests.sh              Harness self-tests (for development)
montoya-api-2026.4.jar    Montoya API JAR
```

## Manual Usage

You can also run the scripts directly without Claude Code:

```bash
# Validate a bambda compiles
bash validate.sh bambdas/Missing-HSTS.java passive

# Test against HTTP fixtures
bash test-bambda.sh bambdas/Missing-HSTS.java passive \
    bambdas/test-data/req.txt bambdas/test-data/resp-no-hsts.txt \
    --expect-issue "HSTS" --expect-severity LOW

# Test for false positives
bash test-bambda.sh bambdas/Missing-HSTS.java passive \
    bambdas/test-data/req.txt bambdas/test-data/resp-with-hsts.txt \
    --expect-no-issues

# Package for Burp
bash package-bambda.sh bambdas/Missing-HSTS.java "Missing HSTS" passive-request
```

## License

This project is intended for authorized security testing only.

## Author

Tib3rius (tib3rius@tib3rius.com)
