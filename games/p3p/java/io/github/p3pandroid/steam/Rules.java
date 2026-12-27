package io.github.p3pandroid.steam;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** games/p3p/achievements.txt: which achievement each trophy of the game is, and whether that has been verified. */
public final class Rules {
    public static final class Rule {
        public final String api, title;
        public final boolean verified;

        Rule(String api, String title, boolean verified) {
            this.api = api;
            this.title = title;
            this.verified = verified;
        }
    }

    private final Map<Integer, Rule> trophies = new HashMap<>();
    private Rule all;

    /** Throws on a line it does not understand: a rule is never guessed. */
    public static Rules read(Reader text) throws IOException {
        Rules out = new Rules();
        BufferedReader in = new BufferedReader(text);
        for (String line; (line = in.readLine()) != null; ) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int equals = line.indexOf('=');
            String[] parts = line.substring(equals + 1).split("\\|", 3);
            if (equals <= 0 || parts.length != 3) throw new IOException("bad rule: " + line);
            String condition = parts[0].trim(), state = parts[1].trim(), title = parts[2].trim();
            if (!state.equals("verified") && !state.equals("unverified")) throw new IOException("bad rule: " + line);
            Rule rule = new Rule(line.substring(0, equals).trim(), title.split(":", 2)[0], state.equals("verified"));
            Rule before;
            if (condition.equals("all")) {
                before = out.all;
                out.all = rule;
            } else if (condition.matches("trophy \\d{1,2}")) {
                before = out.trophies.put(Integer.parseInt(condition.substring(7)), rule);
            } else {
                throw new IOException("bad rule: " + line);
            }
            if (before != null) throw new IOException("two rules for " + condition);
        }
        return out;
    }

    /** Null when there is none. */
    public Rule trophy(int number) { return trophies.get(number); }

    /** The one for having every other, when it is verified; else null. */
    public String completion() { return all != null && all.verified ? all.api : null; }
}
