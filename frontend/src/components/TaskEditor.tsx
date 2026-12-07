import { useState, type FormEvent } from 'react';
import type { Priority, Task, TaskInput } from '../types';

interface Props {
  task: Task;
  onSave: (input: TaskInput) => Promise<void>;
  onCancel: () => void;
}

export default function TaskEditor({ task, onSave, onCancel }: Props) {
  const [title, setTitle] = useState(task.title);
  const [description, setDescription] = useState(task.description ?? '');
  const [priority, setPriority] = useState<Priority>(task.priority);
  const [dueDate, setDueDate] = useState(task.dueDate ?? '');

  function submit(e: FormEvent) {
    e.preventDefault();
    onSave({ title, description: description || null, priority, dueDate: dueDate || null });
  }

  return (
    <div className="modal-backdrop" onClick={onCancel}>
      <form className="card modal" role="dialog" aria-label="Edit task" onSubmit={submit} onClick={(e) => e.stopPropagation()}>
        <h3>Edit task</h3>
        <label>
          Title
          <input value={title} onChange={(e) => setTitle(e.target.value)} required maxLength={120} />
        </label>
        <label>
          Description
          <textarea rows={4} value={description} onChange={(e) => setDescription(e.target.value)} maxLength={2000} />
        </label>
        <div className="row">
          <label>
            Priority
            <select value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
            </select>
          </label>
          <label>
            Due date
            <input type="date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
          </label>
        </div>
        <div className="row end">
          <button type="button" onClick={onCancel}>Cancel</button>
          <button type="submit" className="primary">Save</button>
        </div>
      </form>
    </div>
  );
}
