package io.github.heatwaveqc.tyr.progression.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Bounded read-only client prediction projection; never accepted from clients. */
public final class MiningPredictionRules {
    private MiningPredictionRules(){}
    private static final class SetHolder {static final java.util.Set<String> FLAT_TOOLS=java.util.Set.of("","dragon_claw");}
    public static final int MAX_ENCODED=32768, MAX_RULES=128;
    public record Rule(String kind,String selector,String tool,double amount,boolean emptyHand,boolean unarmored,String exclusions){
        public Rule(String kind,String selector,String tool,double amount,boolean emptyHand,boolean unarmored){
            this(kind,selector,tool,amount,emptyHand,unarmored,"");
        }
        public Rule {
            if(selector==null||selector.length()>256||!selector.matches("(?:\\*|#?[a-z0-9_.-]+:[a-z0-9_./-]+)?"))
                throw new IllegalArgumentException("Invalid mining selector");
            validateExclusions(exclusions);
            if(!kind.equals("native")&&!exclusions.isEmpty())throw new IllegalArgumentException("Unexpected exclusions");
            if(!Double.isFinite(amount)||Math.abs(amount)>(kind.equals("native_speed")?2000000:1000000)||tool==null)
                throw new IllegalArgumentException("Invalid mining value");
            switch(kind){
                case "speed" -> {if(!tool.isEmpty())throw new IllegalArgumentException("Unexpected tool");}
                case "flat" -> {if(!SetHolder.FLAT_TOOLS.contains(tool)||amount<0)throw new IllegalArgumentException("Invalid flat mining rule");}
                case "native" -> {if(!tool.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||tool.length()>256||amount!=0)
                    throw new IllegalArgumentException("Invalid native harvest tool");}
                case "native_speed" -> {if(!tool.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")||tool.length()>256||amount<1||!emptyHand||!unarmored||selector.isEmpty()||selector.equals("*"))
                    throw new IllegalArgumentException("Invalid native speed rule");}
                case "tier" -> {if(!tool.isEmpty()||amount<0||amount>1000000||amount!=Math.floor(amount))
                    throw new IllegalArgumentException("Invalid harvest tier");}
                default -> throw new IllegalArgumentException("Unknown mining rule");
            }
        }
        public boolean eligible(boolean empty,boolean bare){return (!emptyHand||empty)&&(!unarmored||bare);}
    }
    public static void validateExclusions(String exclusions){
        if(exclusions==null||exclusions.length()>2048)throw new IllegalArgumentException("Invalid mining exclusions");
        if(!exclusions.isEmpty()){
            String[] parts=exclusions.split(",",-1);
            if(parts.length>8)throw new IllegalArgumentException("Too many mining exclusions");
            for(String part:parts)if(!part.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+"))throw new IllegalArgumentException("Invalid mining exclusion");
        }
    }
    public static boolean excluded(String exclusions,Predicate<String> matches){
        if(exclusions.isEmpty())return false;
        for(String part:exclusions.split(","))if(matches.test(part))return true;
        return false;
    }
    public static String encode(List<Rule> rules){
        if(rules.size()>MAX_RULES)throw new IllegalArgumentException("Too many mining rules");
        String result=String.join("\n",rules.stream().map(r->String.join("\t",r.kind(),r.selector(),r.tool(),
            Double.toString(r.amount()),r.emptyHand()?"1":"0",r.unarmored()?"1":"0")+(r.exclusions().isEmpty()?"":"\t"+r.exclusions())).sorted().toList());
        if(result.length()>MAX_ENCODED)throw new IllegalArgumentException("Mining projection too large");
        return result;
    }
    public static List<Rule> decode(String text){
        if(text==null||text.length()>MAX_ENCODED)throw new IllegalArgumentException("Invalid mining projection");
        if(text.isEmpty())return List.of();
        String[] rows=text.split("\n",-1);
        if(rows.length>MAX_RULES)throw new IllegalArgumentException("Too many mining rules");
        var rules=new ArrayList<Rule>();
        for(String row:rows){
            String[] fields=row.split("\t",-1);
            if((fields.length!=6&&fields.length!=7)||!fields[4].matches("[01]")||!fields[5].matches("[01]"))
                throw new IllegalArgumentException("Malformed mining rule");
            rules.add(new Rule(fields[0],fields[1],fields[2],Double.parseDouble(fields[3]),
                fields[4].equals("1"),fields[5].equals("1"),fields.length==7?fields[6]:""));
        }
        return List.copyOf(rules);
    }
    public static double scale(List<Rule> rules,Predicate<String> matches,boolean empty,boolean bare){
        double result=1;
        for(var r:rules)if(r.kind().equals("speed")&&r.eligible(empty,bare)&&matches.test(r.selector()))result+=r.amount();
        return result;
    }
}
