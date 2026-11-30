package com.quizalarm.app;

public class Question {
    public long id;
    public String domain;
    public String prompt;
    public String choice1;
    public String choice2;
    public String choice3;
    public String choice4;
    public int answerIndex;

    public String[] choices() {
        return new String[]{choice1, choice2, choice3, choice4};
    }
}
