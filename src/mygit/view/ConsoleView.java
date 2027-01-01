package mygit.view;

import java.util.Scanner;

public class ConsoleView {

    private final CommandParser parser;
    private final CommandHandler handler;

    public ConsoleView(CommandParser parser, CommandHandler handler) {

        this.parser = parser;
        this.handler = handler;
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);

        System.out.println("Welcome to MyGit!");
        System.out.println("Type 'exit' to quit.");

        while (true) {

            System.out.print("mygit> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String input = scanner.nextLine().trim();

            if (input.equals("exit")) {
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            execute(input);
        }

        System.out.println("Goodbye!");

        scanner.close();
    }

    private void execute(String input) {

        try {

            String[] args = parser.parse(input);

            String result = handler.execute(args);

            if (result != null && !result.isEmpty()) {
                System.out.println(result);
            }

        } catch (RuntimeException e) {

            System.out.println("Error: " + e.getMessage());
        }
    }
}