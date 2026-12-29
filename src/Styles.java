package dev.odstudios.aether;

final class Styles {
    static final String[] names={"Bold","Italic","Bold italic","Script","Bold script","Fraktur","Bold Fraktur",
        "Double struck","Sans","Sans bold","Sans italic","Sans bold italic","Monospace","Circled","Full width",
        "Underline","Double underline","Strikethrough","Overline","Spaced"};
    static final int[] bases={0x1d400,0x1d434,0x1d468,0x1d49c,0x1d4d0,0x1d504,0x1d56c,0x1d538,
        0x1d5a0,0x1d5d4,0x1d608,0x1d63c,0x1d670,0x24b6,0xff21};
    static final int[] digits={0x1d7ce,0,0,0,0,0,0,0x1d7d8,0x1d7e2,0x1d7ec,0,0,0x1d7f6,0,0xff10};
    // Unicode encodes some mathematical letters in Letterlike Symbols.
    private static int letter(int style,char c){
        String holes="",symbols="";
        switch(style){
            case 1:holes="h";symbols="ℎ";break;
            case 3:holes="BEFHILMRego";symbols="ℬℰℱℋℐℒℳℛℯℊℴ";break;
            case 5:holes="CHIRZ";symbols="ℭℌℑℜℨ";break;
            case 7:holes="CHNPQRZ";symbols="ℂℍℕℙℚℝℤ";break;
        }
        int pos=holes.indexOf(c);
        if(pos>=0)return symbols.charAt(pos);
        return bases[style]+(c<='Z'?c-'A':(style==14?32:26)+c-'a');
    }
    static String apply(int style,String input){
        StringBuilder out=new StringBuilder();
        for(char c:input.toCharArray()){
            boolean latin=c>='a'&&c<='z'||c>='A'&&c<='Z',digit=c>='0'&&c<='9';
            if(style>=bases.length){
                if(style==19&&out.length()>0&&(latin||digit))out.append(' ');
                out.append(c);
                if(style!=19&&(latin||digit))out.append("\u0332\u0333\u0336\u0305".charAt(style-bases.length));
            }else if(latin)out.appendCodePoint(letter(style,c));
            else if(digit&&digits[style]!=0)out.appendCodePoint(digits[style]+c-'0');
            else if(digit&&style==13)out.appendCodePoint(c=='0'?0x24ea:0x2460+c-'1');
            else out.append(c);
        }
        return out.toString();
    }
}
