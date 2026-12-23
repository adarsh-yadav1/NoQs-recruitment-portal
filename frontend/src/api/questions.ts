import { api } from './client';
import type { Feedback, Question, QuestionCategory } from '../types/api';

export function listQuestions(interviewId: string, token: string): Promise<Question[]> {
  return api<Question[]>(`/interviews/${interviewId}/questions`, {}, token);
}

export function addQuestion(
  interviewId: string,
  category: QuestionCategory,
  text: string,
  token: string,
): Promise<Question> {
  return api<Question>(
    `/interviews/${interviewId}/questions`,
    { method: 'POST', body: JSON.stringify({ category, text }) },
    token,
  );
}

export function generateQuestions(interviewId: string, token: string): Promise<Question[]> {
  return api<Question[]>(`/interviews/${interviewId}/questions/generate`, { method: 'POST' }, token);
}

export function toggleQuestionCompleted(
  questionId: string,
  completed: boolean,
  token: string,
): Promise<Question> {
  return api<Question>(
    `/questions/${questionId}`,
    { method: 'PATCH', body: JSON.stringify({ completed }) },
    token,
  );
}

export function submitFeedback(
  interviewId: string,
  payload: Feedback,
  token: string,
): Promise<Feedback> {
  return api<Feedback>(
    `/interviews/${interviewId}/feedback`,
    { method: 'POST', body: JSON.stringify(payload) },
    token,
  );
}

export function getFeedback(interviewId: string, token: string): Promise<Feedback> {
  return api<Feedback>(`/interviews/${interviewId}/feedback`, {}, token);
}
