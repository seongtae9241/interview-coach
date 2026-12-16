-- 중요도의 근거.
-- frequency_sources: 이 질문이 실린 공개 기술면접 질문 모음(GitHub 저장소) 목록. JSON 문자열 배열로 저장한다.
-- importance_basis: PUBLIC_SOURCES 면 그 등장 횟수로 중요도를 정했고, AI_ESTIMATE 면 자료가 부족해 AI 가 추정했다.
alter table question add column frequency_sources text default '[]' not null;
alter table question add column importance_basis varchar(20) default 'AI_ESTIMATE' not null;
