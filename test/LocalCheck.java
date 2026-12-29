package dev.odstudios.aether;

public class LocalCheck {
    static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        String gemma=Prompt.build("google_gemma-3-270m-it","Note","Hi","Hello","Next",0);
        check(gemma.equals("<bos><start_of_turn>user\nNote\n\nHi<end_of_turn>\n<start_of_turn>model\nHello<end_of_turn>\n<start_of_turn>user\nNext<end_of_turn>\n<start_of_turn>model\n"));
        check(!Prompt.clean("<end_of_turn><|im_end|>").contains("<end_of_turn>"));
        for(String[] row:Catalog.ALL){
            String text=Prompt.build(row[0],"","","","Hi",0);
            check(text.contains("/no_think")==row[0].contains("Qwen3"));
            check(text.startsWith("<bos>")==row[0].contains("gemma"));
            check(row[3].matches(".*/resolve/[0-9a-f]{40}/.*\\.(gguf|litertlm)"));
        }
        ReplyBuffer stream=new ReplyBuffer();StringBuilder seen=new StringBuilder();
        for(byte b:"Hi 👀 你好".getBytes(java.nio.charset.StandardCharsets.UTF_8)){stream.write(b);seen.append(stream.delta());}
        check(seen.toString().equals("Hi 👀 你好"));
        var turns=Prompt.recent(java.util.Arrays.asList(new String[]{"YOU","one"},new String[]{"AETHER","two"},new String[]{"YOU","three"},new String[]{"AETHER","four"}),"three","four");
        check(turns.size()==2&&Prompt.build("Qwen3","",turns,"five",0).contains("one"));
        check(Prompt.recent(java.util.Arrays.asList(new String[]{"YOU","a"},new String[]{"AETHER","b".repeat(1200)}),"a","b".repeat(1200)).isEmpty());
        CpuHistory cpu=new CpuHistory();
        cpu.add(0,89);cpu.add(1500,31);cpu.add(301000,12);
        check(cpu.recentPeak()==31&&cpu.peak==89);
        cpu.add(602000,-1);
        check(cpu.points.isEmpty()&&cpu.peak==89);
        System.out.println("Prompt, catalog and CPU history checks passed");
    }
}
