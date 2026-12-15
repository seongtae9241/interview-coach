-- 질문·보기 id 를 시퀀스(50개 단위)로 받아 INSERT 를 묶음으로 보내기 위한 시퀀스.
-- 기존 identity 로 이미 들어간 id 와 절대 겹치지 않도록 충분히 큰 값에서 시작한다.
-- (id 는 내부 식별자라 값의 크기는 의미가 없다)
create sequence question_seq start with 1000000 increment by 50;
create sequence question_choice_seq start with 1000000 increment by 50;
