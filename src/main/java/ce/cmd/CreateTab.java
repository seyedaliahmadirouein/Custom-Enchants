package ce.cmd;

import ce.effect.Effects;
import org.bukkit.command.*;
import org.bukkit.util.StringUtil;

import java.util.*;

public class CreateTab implements TabCompleter {

    private static final List<String> ROOT = List.of("create");
    private static final List<String> KEYWORDS = List.of("lvl", "effects", "apply");
    private static final List<String> LEVELS = List.of("1","2","3","4","5","6","7","8","9","10");

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> res = new ArrayList<>();
        if (args.length == 1) {
            StringUtil.copyPartialMatches(args[0], ROOT, res);
            return res;
        }

        if (args[0].equalsIgnoreCase("create")) {
            if (args.length == 2) {
                // suggest lvl keyword after name
                StringUtil.copyPartialMatches(args[1], List.of("lvl","effects","apply"), res);
                return res;
            }

            List<String> asList = Arrays.asList(args);
            if (!asList.contains("lvl")) {
                StringUtil.copyPartialMatches(args[args.length-1], List.of("lvl"), res);
                return res;
            }
            if (asList.contains("lvl") && asList.indexOf("lvl") == args.length-2) {
                // suggest level numbers
                StringUtil.copyPartialMatches(args[args.length-1], LEVELS, res);
                return res;
            }

            if (!asList.contains("effects")) {
                StringUtil.copyPartialMatches(args[args.length-1], List.of("effects"), res);
                return res;
            }

            if (asList.contains("effects") && !asList.contains("apply")) {
                // suggest effect names
                String current = args[args.length-1];
                List<String> effs = new ArrayList<>(Effects.allowedNames());
                StringUtil.copyPartialMatches(current, effs, res);
                return res;
            }

            if (!asList.contains("apply")) {
                StringUtil.copyPartialMatches(args[args.length-1], List.of("apply"), res);
                return res;
            }

            if (asList.contains("apply")) {
                List<String> applies = List.of("SWORD","AXE","BOW","ARMOR","ALL","TOOLS","HELMET","CHESTPLATE","LEGGINGS","BOOTS");
                String current = args[args.length-1];
                StringUtil.copyPartialMatches(current.toUpperCase(), applies, res);
                return res;
            }
        }

        return Collections.emptyList();
    }
}
