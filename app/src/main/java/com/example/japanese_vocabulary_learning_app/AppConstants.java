package com.example.japanese_vocabulary_learning_app;

public final class AppConstants {
    private AppConstants() { }

    public static final String EXTRA_VOCABULARY = "extra_vocabulary";
    public static final String EXTRA_LESSON = "extra_lesson";
    public static final String EXTRA_LEVEL = "extra_level";
    public static final String EXTRA_QUIZ_RESULT = "extra_quiz_result";
    public static final String EXTRA_QUIZ_QUESTION_COUNT = "extra_quiz_question_count";
    public static final String EXTRA_QUIZ_WRONG_ANSWERS = "extra_quiz_wrong_answers";
    public static final String EXTRA_QUIZ_RETRY_QUESTIONS = "extra_quiz_retry_questions";
    public static final String EXTRA_QUIZ_IS_RETRY = "extra_quiz_is_retry";
    public static final String EXTRA_QUIZ_SAVE_SUCCESS = "extra_quiz_save_success";

    public static final String STATE_QUIZ_SESSION_ID = "state_quiz_session_id";
    public static final String STATE_QUIZ_QUESTIONS = "state_quiz_questions";
    public static final String STATE_QUIZ_WRONG_ANSWERS = "state_quiz_wrong_answers";
    public static final String STATE_QUIZ_RETRY_WRONG_QUESTIONS = "state_quiz_retry_wrong_questions";
    public static final String STATE_QUIZ_CURRENT_INDEX = "state_quiz_current_index";
    public static final String STATE_QUIZ_CORRECT_COUNT = "state_quiz_correct_count";
    public static final String STATE_QUIZ_SELECTED_OPTION = "state_quiz_selected_option";
    public static final String STATE_QUIZ_HAS_ANSWERED = "state_quiz_has_answered";
    public static final String STATE_QUIZ_FINISHED_AT = "state_quiz_finished_at";
    public static final String STATE_QUIZ_IS_FINISHING = "state_quiz_is_finishing";
    public static final String STATE_QUIZ_IS_RETRY = "state_quiz_is_retry";

    public static final String STATE_FLASHCARD_PENDING_SAVE_ID = "state_flashcard_pending_save_id";
    public static final String STATE_FLASHCARD_PENDING_VOCAB_ID = "state_flashcard_pending_vocab_id";
    public static final String STATE_FLASHCARD_PENDING_CARD_INDEX = "state_flashcard_pending_card_index";
    public static final String STATE_FLASHCARD_PENDING_STATUS = "state_flashcard_pending_status";

    public static final String LEVEL_N5 = "N5";
    public static final String LEVEL_N4 = "N4";

    public static final String PREF_SETTINGS = "kotoba_settings";
    public static final String KEY_ONBOARDING_COMPLETE = "onboarding_complete";
    public static final String STATUS_LEARNED = "learned";
    public static final String STATUS_REVIEW = "review";

    public static final String EXTRA_SHUFFLE = "extra_flashcard_shuffle";
    public static final String EXTRA_LIMIT = "extra_flashcard_limit";
    public static final String EXTRA_FRONT_MEANING = "extra_flashcard_front_meaning";
    public static final String EXTRA_REVIEW_ONLY = "extra_flashcard_review_only";

    public static final String EXTRA_ONBOARDING_REPLAY = "extra_onboarding_replay";
    public static final String STATE_ONBOARDING_PAGE = "state_onboarding_page";

    public static final String KEY_DEFAULT_FRONT_MEANING = "default_front_meaning";
    public static final String KEY_DEFAULT_SHUFFLE = "default_shuffle";
    public static final String KEY_DAILY_GOAL = "daily_goal";
    public static final int DEFAULT_DAILY_GOAL = 10;

    public static final String EXTRA_STUDY_MODE = "extra_study_mode";
    public static final String STUDY_MODE_DUE = "due";
}
