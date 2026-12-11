// Intentional SonarQube JavaScript test samples (bugs, code smells, security hotspots).
// TODO: Remove sample file after SonarQube testing (javascript:S1135).

var legacyGlobalFlag = true; // Prefer let/const (javascript:S3504).

function jsBugAndSmellSamples(input, unusedParam) {
  var unusedLocal = "never-read"; // Unused local (javascript:S1481) & var (javascript:S3504).
  let deadStore = 10;
  deadStore = 20; // Dead store (javascript:S1854).

  // Return value ignored (javascript:S2201).
  String(input).trim();

  // Loose equality (javascript:S1440).
  if (input == "admin") {
    return 1;
  }

  // Identical expressions on both sides (javascript:S1764).
  if (deadStore === deadStore) {
    deadStore += 1;
  }

  // Identical branches in conditional (javascript:S3923).
  if (legacyGlobalFlag) {
    return deadStore + 1;
  } else {
    return deadStore + 1;
  }
}

// High cognitive complexity (javascript:S3776) & missing braces (javascript:S2681).
function jsComplexBranching(items, mode) {
  let score = 0;
  if (items) {
    for (const item of items) {
      if (item && item.enabled) {
        if (mode === "strict") {
          if (item.weight > 10) {
            score += 5;
          } else if (item.weight > 5) {
            score += 3;
          } else {
            score += 1;
          }
        } else if (mode === "relaxed") {
          if (item.fallback) {
            score += 2;
          }
        }
      } else if (item && item.archived) {
        score -= 1;
      }
    }
  }
  if (score < 0)
    score = 0;
    return score;
}

// Weak PRNG security hotspot (javascript:S2245) & hardcoded secret pattern (javascript:S2068).
function jsSecurityHotspots() {
  const password = "sample-js-password";
  const randomValue = Math.random();
  return password.length + randomValue;
}

// Empty function body (javascript:S1186).
function jsEmptyFunction() {}
