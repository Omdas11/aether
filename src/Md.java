package dev.odstudios.aether;

import java.util.*;

/**
 * Pure-Java Markdown block parser plus LaTeX-to-Unicode conversion.
 * No Android imports, so test/MdCheck.java can run it on the JVM.
 * Rendering lives in Markdown.java. Raw source is always kept by the
 * caller, so copy/export never lose the original text.
 */
final class Md {
    static final int PARA=0, HEAD=1, CODE=2, QUOTE=3, ITEM=4, TABLE=5, RULE=6, MATH=7;
    static final class Block {
        final int type, level;       // heading level, or list indent level
        final String text;           // raw inline text / code body / math source
        final String extra;          // code language, or ordered-list marker
        final List<String[]> rows;   // table only: row 0 is the header
        Block(int type,int level,String text,String extra,List<String[]> rows){
            this.type=type;this.level=level;this.text=text;this.extra=extra;this.rows=rows;
        }
    }
    private static Block b(int t,int l,String text){return new Block(t,l,text,"",null);}

    static List<Block> parse(String src){
        List<Block> out=new ArrayList<>();
        if(src==null)return out;
        String[] lines=src.replace("\r\n","\n").replace('\r','\n').split("\n",-1);
        StringBuilder para=new StringBuilder();
        Runnable flush=()->{
            String t=para.toString().trim();
            if(!t.isEmpty())out.add(b(PARA,0,t));
            para.setLength(0);
        };
        for(int i=0;i<lines.length;i++){
            String line=lines[i], trim=line.trim();
            // Fenced code
            if(trim.startsWith("```")||trim.startsWith("~~~")){
                flush.run();
                String fence=trim.substring(0,3), lang=trim.substring(3).trim();
                StringBuilder code=new StringBuilder();
                while(++i<lines.length&&!lines[i].trim().startsWith(fence)){
                    if(code.length()>0)code.append('\n');
                    code.append(lines[i]);
                }
                out.add(new Block(CODE,0,code.toString(),lang,null));
                continue;
            }
            // Display math $$...$$ or \[...\]
            if(trim.startsWith("$$")||trim.startsWith("\\[")){
                flush.run();
                String close=trim.startsWith("$$")?"$$":"\\]";
                String rest=trim.substring(2);
                StringBuilder math=new StringBuilder();
                if(rest.endsWith(close)&&rest.length()>2){
                    math.append(rest,0,rest.length()-2);
                }else{
                    math.append(rest);
                    while(++i<lines.length){
                        String l=lines[i].trim();
                        if(l.endsWith(close)){math.append(' ').append(l,0,l.length()-2);break;}
                        math.append(' ').append(l);
                    }
                }
                out.add(b(MATH,0,math.toString().trim()));
                continue;
            }
            if(trim.isEmpty()){flush.run();continue;}
            // Heading
            if(trim.startsWith("#")){
                int n=0;while(n<trim.length()&&trim.charAt(n)=='#')n++;
                if(n<=6&&n<trim.length()&&trim.charAt(n)==' '){
                    flush.run();out.add(b(HEAD,n,trim.substring(n+1).trim()));continue;
                }
            }
            // Horizontal rule
            if(trim.matches("(-{3,}|\\*{3,}|_{3,})")){flush.run();out.add(b(RULE,0,""));continue;}
            // Table: header row followed by |---| separator
            if(trim.contains("|")&&i+1<lines.length&&lines[i+1].trim().matches("\\|?[\\s:|-]+\\|?")&&lines[i+1].contains("-")){
                flush.run();
                List<String[]> rows=new ArrayList<>();
                rows.add(cells(trim));
                i++; // separator
                while(i+1<lines.length&&lines[i+1].trim().contains("|")&&!lines[i+1].trim().isEmpty()){
                    rows.add(cells(lines[++i].trim()));
                }
                out.add(new Block(TABLE,0,"","",rows));
                continue;
            }
            // Blockquote (consecutive lines merge)
            if(trim.startsWith(">")){
                flush.run();
                StringBuilder q=new StringBuilder(trim.replaceFirst("^>\\s?",""));
                while(i+1<lines.length&&lines[i+1].trim().startsWith(">")){
                    q.append('\n').append(lines[++i].trim().replaceFirst("^>\\s?",""));
                }
                out.add(b(QUOTE,0,q.toString().trim()));
                continue;
            }
            // List item: - * + or 1. / 1)
            java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("^(\\s*)(?:([-+*])|(\\d{1,3})[.)])\\s+(.*)$").matcher(line);
            if(m.matches()){
                flush.run();
                int indent=m.group(1).replace("\t","    ").length()/2;
                String marker=m.group(3)!=null?m.group(3)+".":"•";
                StringBuilder item=new StringBuilder(m.group(4).trim());
                // Continuation lines indented under the item
                while(i+1<lines.length){
                    String next=lines[i+1];
                    if(next.trim().isEmpty()||next.matches("^\\s*(?:[-+*]|\\d{1,3}[.)])\\s+.*"))break;
                    if(next.startsWith("  ")||next.startsWith("\t")){item.append(' ').append(next.trim());i++;}
                    else break;
                }
                out.add(new Block(ITEM,Math.min(indent,4),item.toString(),marker,null));
                continue;
            }
            if(para.length()>0)para.append('\n');
            para.append(trim);
        }
        flush.run();
        return out;
    }
    private static String[] cells(String row){
        String r=row.trim();
        if(r.startsWith("|"))r=r.substring(1);
        if(r.endsWith("|"))r=r.substring(0,r.length()-1);
        String[] parts=r.split("\\|",-1);
        for(int i=0;i<parts.length;i++)parts[i]=parts[i].trim();
        return parts;
    }

    // ---------- LaTeX -> readable Unicode (offline, no TeX engine) ----------
    private static final Map<String,String> SYM=new HashMap<>();
    static{
        String[][] pairs={
            {"alpha","α"},{"beta","β"},{"gamma","γ"},{"delta","δ"},{"epsilon","ε"},{"varepsilon","ε"},
            {"zeta","ζ"},{"eta","η"},{"theta","θ"},{"vartheta","ϑ"},{"iota","ι"},{"kappa","κ"},
            {"lambda","λ"},{"mu","μ"},{"nu","ν"},{"xi","ξ"},{"pi","π"},{"rho","ρ"},{"sigma","σ"},
            {"tau","τ"},{"upsilon","υ"},{"phi","φ"},{"varphi","φ"},{"chi","χ"},{"psi","ψ"},{"omega","ω"},
            {"Gamma","Γ"},{"Delta","Δ"},{"Theta","Θ"},{"Lambda","Λ"},{"Xi","Ξ"},{"Pi","Π"},
            {"Sigma","Σ"},{"Phi","Φ"},{"Psi","Ψ"},{"Omega","Ω"},
            {"times","×"},{"cdot","·"},{"div","÷"},{"pm","±"},{"mp","∓"},{"leq","≤"},{"le","≤"},
            {"geq","≥"},{"ge","≥"},{"neq","≠"},{"ne","≠"},{"approx","≈"},{"equiv","≡"},{"propto","∝"},
            {"infty","∞"},{"partial","∂"},{"nabla","∇"},{"sum","Σ"},{"prod","Π"},{"int","∫"},
            {"oint","∮"},{"sqrt","√"},{"rightarrow","→"},{"to","→"},{"leftarrow","←"},
            {"Rightarrow","⇒"},{"Leftarrow","⇐"},{"leftrightarrow","↔"},{"mapsto","↦"},
            {"in","∈"},{"notin","∉"},{"subset","⊂"},{"subseteq","⊆"},{"cup","∪"},{"cap","∩"},
            {"emptyset","∅"},{"forall","∀"},{"exists","∃"},{"angle","∠"},{"perp","⊥"},
            {"parallel","∥"},{"degree","°"},{"circ","°"},{"prime","′"},{"hbar","ℏ"},
            {"ell","ℓ"},{"Re","ℜ"},{"Im","ℑ"},{"aleph","ℵ"},{"therefore","∴"},{"because","∵"},
            {"sim","∼"},{"simeq","≃"},{"cong","≅"},{"ll","≪"},{"gg","≫"},{"ast","*"},
            {"dagger","†"},{"oplus","⊕"},{"otimes","⊗"},{"odot","⊙"},{"land","∧"},{"lor","∨"},
            {"neg","¬"},{"mid","∣"},{"langle","⟨"},{"rangle","⟩"},{"lfloor","⌊"},{"rfloor","⌋"},
            {"lceil","⌈"},{"rceil","⌉"},{"ldots","…"},{"cdots","⋯"},{"vdots","⋮"},{"ddots","⋱"},
            {"quad","  "},{"qquad","    "},{"displaystyle",""},{"limits",""},{"nolimits",""},
            {"left",""},{"right",""},{"big",""},{"Big",""},{"bigg",""},{"Bigg",""},
            {"operatorname",""},{"mathrm",""},{"mathbf",""},{"mathit",""},{"mathbb",""},
            {"mathcal",""},{"text",""},{"textbf",""},{"textit",""},{"overline",""},{"underline",""},
            {"hat",""},{"vec",""},{"bar",""},{"tilde",""},{"dot",""},{"ddot",""}
        };
        for(String[] p:pairs)SYM.put(p[0],p[1]);
    }
    private static final String SUP="⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾ⁿⁱ";
    private static final String SUB="₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎ₙᵢ";
    private static String script(String s,boolean sup){
        StringBuilder out=new StringBuilder();
        for(char c:s.toCharArray()){
            int idx="0123456789+-=()ni".indexOf(c);
            if(idx<0)return (sup?"^":"_")+"("+s+")";
            out.append((sup?SUP:SUB).charAt(idx));
        }
        return out.toString();
    }
    /** Convert a LaTeX math fragment to plain Unicode text. */
    static String latex(String src){
        if(src==null)return "";
        String s=src.trim();
        // \frac{a}{b} and \dfrac / \tfrac, repeatedly for nesting
        for(int guard=0;guard<8;guard++){
            java.util.regex.Matcher m=java.util.regex.Pattern
                .compile("\\\\[dt]?frac\\{([^{}]*)\\}\\{([^{}]+)\\}").matcher(s);
            if(!m.find())break;
            String a=latex(m.group(1)), b=latex(m.group(2));
            String rep=(a.length()>1?"("+a+")":a)+"/"+(b.length()>1?"("+b+")":b);
            s=s.substring(0,m.start())+rep+s.substring(m.end());
        }
        // \sqrt{x} / \sqrt[n]{x}
        s=s.replaceAll("\\\\sqrt\\[([^\\]]+)\\]\\{([^{}]+)\\}","√[$1]($2)");
        s=s.replaceAll("\\\\sqrt\\{([^{}]+)\\}","√($1)");
        // \binom{a}{b}
        s=s.replaceAll("\\\\binom\\{([^{}]+)\\}\\{([^{}]+)\\}","C($1,$2)");
        // Commands with a braced argument we keep: \text{...} etc. handled by
        // dropping the command name below; first unwrap simple groups after ^ _
        StringBuilder out=new StringBuilder();
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            if(c=='\\'){
                int j=i+1;
                while(j<s.length()&&Character.isLetter(s.charAt(j)))j++;
                if(j==i+1){ // escaped char like \{ \, \; \!
                    if(j<s.length()){
                        char e=s.charAt(j);
                        if(e==','||e==';'||e==':'||e==' ')out.append(' ');
                        else if(e!='!')out.append(e);
                        i=j;
                    }
                    continue;
                }
                String name=s.substring(i+1,j);
                String sym=SYM.get(name);
                out.append(sym!=null?sym:name);
                i=j-1;
                continue;
            }
            if((c=='^'||c=='_')&&i+1<s.length()){
                boolean sup=c=='^';
                if(s.charAt(i+1)=='{'){
                    int depth=1,j=i+2;
                    while(j<s.length()&&depth>0){
                        if(s.charAt(j)=='{')depth++;
                        else if(s.charAt(j)=='}')depth--;
                        j++;
                    }
                    out.append(script(latex(s.substring(i+2,j-1)),sup));
                    i=j-1;
                }else{
                    out.append(script(String.valueOf(s.charAt(i+1)),sup));
                    i++;
                }
                continue;
            }
            if(c=='{'||c=='}'||c=='$')continue;
            out.append(c);
        }
        return out.toString().replaceAll("\\s+"," ").trim();
    }
}
