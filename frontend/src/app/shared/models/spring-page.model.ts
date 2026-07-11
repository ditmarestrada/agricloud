export interface SpringPage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number; // página actual (NO "page")
  size: number;
}
