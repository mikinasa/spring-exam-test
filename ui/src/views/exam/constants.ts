// 在线考试前端常量与中文映射，与后端枚举保持一致

export interface LabelOption {
  value: string;
  label: string;
  tagType?: 'primary' | 'success' | 'info' | 'warning' | 'danger';
}

export const QUESTION_TYPES: LabelOption[] = [
  { value: 'SINGLE', label: '单选' },
  { value: 'MULTI', label: '多选' },
  { value: 'JUDGE', label: '判断' }
];

export const COMPOSE_TYPES: LabelOption[] = [
  { value: 'MANUAL', label: '手动组卷' },
  { value: 'RANDOM', label: '随机组卷' }
];

export const PAPER_STATUS: LabelOption[] = [
  { value: 'DRAFT', label: '草稿', tagType: 'info' },
  { value: 'PUBLISHED', label: '已发布', tagType: 'success' },
  { value: 'ENDED', label: '已结束', tagType: 'info' }
];

export const DISPLAY_STATUS: LabelOption[] = [
  { value: 'NOT_STARTED', label: '未开始', tagType: 'info' },
  { value: 'AVAILABLE', label: '可参加', tagType: 'primary' },
  { value: 'IN_PROGRESS', label: '考试中', tagType: 'warning' },
  { value: 'RETAKE_AVAILABLE', label: '待补考', tagType: 'warning' },
  { value: 'RETAKE_IN_PROGRESS', label: '补考中', tagType: 'warning' },
  { value: 'PASSED', label: '及格', tagType: 'success' },
  { value: 'FAILED', label: '不及格', tagType: 'danger' },
  { value: 'ABSENT', label: '缺考', tagType: 'info' }
];

export function labelOf(options: LabelOption[], value?: string): string {
  return options.find((item) => item.value === value)?.label || value || '-';
}

export function tagTypeOf(options: LabelOption[], value?: string): 'primary' | 'success' | 'info' | 'warning' | 'danger' {
  return options.find((item) => item.value === value)?.tagType || 'info';
}

export function questionTypeLabel(value?: string): string {
  return labelOf(QUESTION_TYPES, value);
}

export function paperStatusLabel(value?: string): string {
  return labelOf(PAPER_STATUS, value);
}

export function displayStatusLabel(value?: string): string {
  return labelOf(DISPLAY_STATUS, value);
}

export function displayStatusTag(value?: string): 'primary' | 'success' | 'info' | 'warning' | 'danger' {
  return tagTypeOf(DISPLAY_STATUS, value);
}

export function composeTypeLabel(value?: string): string {
  return labelOf(COMPOSE_TYPES, value);
}

// 字母答案展示：如 AC => A、C
export function answerText(value?: string): string {
  if (!value) return '未作答';
  return value.split('').join('、');
}

// 秒数格式化为 HH:mm:ss
export function formatDuration(seconds?: number | null): string {
  if (seconds === undefined || seconds === null || seconds <= 0) return '00:00:00';
  const total = Math.floor(seconds);
  const h = Math.floor(total / 3600);
  const m = Math.floor((total % 3600) / 60);
  const s = total % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${pad(h)}:${pad(m)}:${pad(s)}`;
}
