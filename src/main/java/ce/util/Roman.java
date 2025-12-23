package ce.util;

public final class Roman {
    private Roman() {}

    public static String toRoman(int num) {
        if (num <= 0) return "I";
        String[] romans = {"M","CM","D","CD","C","XC","L","XL","X","IX","V","IV","I"};
        int[] vals = {1000,900,500,400,100,90,50,40,10,9,5,4,1};
        StringBuilder sb = new StringBuilder();
        for (int i=0;i<vals.length;i++) {
            while (num >= vals[i]) {
                num -= vals[i];
                sb.append(romans[i]);
            }
        }
        return sb.toString();
    }
}
