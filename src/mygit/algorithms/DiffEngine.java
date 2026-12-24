package mygit.algorithms;

public class DiffEngine {

    private DiffEngine() {
    }

    public static String createConflict(String ours, String theirs) {

        StringBuilder result = new StringBuilder();

        result.append("<<<<<<< ours\n");

        result.append(ours);

        // این شرزو میذاریم که اگه اخر محتوا اند لاین نداشت بر اینکه مرتب بمونه فرم نوشته خودمون میریم خط بعدی

        if (!ours.isEmpty() && !ours.endsWith("\n"))  {
            result.append("\n");
        }

        result.append("=======\n");

        result.append(theirs);

        if (!theirs.isEmpty() && !theirs.endsWith("\n"))  {
            result.append("\n");
        }

        result.append(">>>>>>> theirs\n");

        return result.toString();
    }
}