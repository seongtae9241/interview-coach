-- 질문 중요도: 3 단골(면접에서 매우 자주 나옴) · 2 자주 · 1 가끔.
-- 출제할 때 중요도가 높을수록 더 자주 뽑힌다. 값은 시드 JSON 의 importance 로 채워지고, 그 전까지는 2(보통)로 둔다.
alter table question add column importance integer default 2 not null;
