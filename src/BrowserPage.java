package dev.odstudios.aether;

import java.util.*;
import org.jsoup.nodes.*;
import org.jsoup.select.NodeVisitor;

/** Rebuild structural HTML. No source attributes, CSS, URLs or active elements survive. */
final class BrowserPage {
    static final String BASE="https://reader.invalid/link/";
    static final Set<String> TAGS=new HashSet<>(Arrays.asList(
        "article section header footer main nav aside div span p h1 h2 h3 h4 h5 h6 ul ol li dl dt dd table thead tbody tfoot tr th td caption strong b i em small sub sup mark pre code blockquote br hr a".split(" ")));
    final List<String> targets=new ArrayList<>();
    String html;
    void render(Document doc,java.util.function.Function<String,String> resolve){
        StringBuilder out=new StringBuilder("<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width, initial-scale=1'><meta http-equiv=Content-Security-Policy content=\"default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'\"><style>"
            +":root{color-scheme:light dark}body{font:17px/1.55 sans-serif;margin:16px;overflow-wrap:anywhere}h1,h2,h3{line-height:1.2}a{color:#1866ba}pre,blockquote{padding:12px;background:#8882;white-space:pre-wrap;margin:12px 0}table{border-collapse:collapse}td,th{border:1px solid #8887;padding:6px}@media(prefers-color-scheme:dark){a{color:#85cdff}}</style><body>");
        doc.traverse(new NodeVisitor(){
            public void head(Node n,int depth){
                if(n instanceof TextNode){out.append(Entities.escape(((TextNode)n).getWholeText()));return;}
                String tag=n.nodeName();
                if(!TAGS.contains(tag))return;
                out.append('<').append(tag);
                if(tag.equals("a")&&targets.size()<256){
                    String dest=resolve.apply(n.attr("href").trim());
                    if(dest!=null){out.append(" href=\"").append(BASE).append(targets.size()).append("\"");targets.add(dest);}
                }
                out.append('>');
            }
            public void tail(Node n,int depth){
                String tag=n.nodeName();
                if(TAGS.contains(tag)&&!tag.equals("br")&&!tag.equals("hr"))out.append("</").append(tag).append('>');
            }
        });
        html=out.append("</body>").toString();
    }
}
