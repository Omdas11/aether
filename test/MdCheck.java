package dev.odstudios.aether;

public class MdCheck {
    static void expect(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    public static void main(String[] args){
        var blocks=Md.parse("# Title\n\nHello **world** and $x^2$.\n\n- one\n- two\n\n1. first\n2. second\n\n> quoted\n\n```java\nint x=1;\n```\n\n| A | B |\n|---|---|\n| 1 | 2 |\n\n$$\\frac{a}{b}=\\sqrt{c}$$\n\n---\n");
        expect(blocks.get(0).type==Md.HEAD&&blocks.get(0).level==1,"heading");
        expect(blocks.get(1).type==Md.PARA,"paragraph");
        expect(blocks.get(2).type==Md.ITEM&&blocks.get(2).extra.equals("•"),"bullet");
        expect(blocks.get(4).type==Md.ITEM&&blocks.get(4).extra.equals("1."),"numbered");
        expect(blocks.get(6).type==Md.QUOTE&&blocks.get(6).text.equals("quoted"),"quote");
        expect(blocks.get(7).type==Md.CODE&&blocks.get(7).extra.equals("java")
            &&blocks.get(7).text.equals("int x=1;"),"code fence");
        expect(blocks.get(8).type==Md.TABLE&&blocks.get(8).rows.size()==2
            &&blocks.get(8).rows.get(1)[1].equals("2"),"table");
        expect(blocks.get(9).type==Md.MATH,"display math");
        expect(blocks.get(10).type==Md.RULE,"rule");
        // Unclosed fence still renders as code, never crashes.
        expect(Md.parse("```\nopen").get(0).type==Md.CODE,"unclosed fence");
        expect(Md.parse("").isEmpty()&&Md.parse(null).isEmpty(),"empty");
        // LaTeX to Unicode
        expect(Md.latex("x^2+y_i").equals("x²+yᵢ"),"scripts: "+Md.latex("x^2+y_i"));
        expect(Md.latex("\\frac{1}{2}").equals("1/2"),"frac");
        expect(Md.latex("\\alpha+\\beta\\leq\\pi").equals("α+β≤π"),"greek");
        expect(Md.latex("\\sqrt{x+1}").equals("√(x+1)"),"sqrt");
        expect(Md.latex("E=mc^{2}").equals("E=mc²"),"braced script");
        expect(Md.latex("\\sum_{i=1}^{n} i").contains("Σ"),"sum");
        System.out.println("Markdown and LaTeX parser tests passed");
    }
}
