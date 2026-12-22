import { useState } from 'react';
import { Form } from 'react-bootstrap';
import { PRESETS, periodError, presetPeriod, weekOf } from '../utils/sales';

// Choices that ask for dates, after the presets
const CALENDAR_WEEK = 'calendar-week';
const RANGE = 'range';

// Period of the sales: a preset until today, a week of the calendar (from Monday to Sunday) or from a day to another.
// period: { from, to } (yyyy-mm-dd), the one shown at first, which is the one of the preset initialOption.
// onChange receives only valid periods: with a wrong one the reason is shown and the data does not change.
export default function PeriodPicker({ initialOption, period, today, onChange }) {
  const [option, setOption] = useState(initialOption);
  const [weekDay, setWeekDay] = useState(today);
  const [range, setRange] = useState(period);
  const error = option === RANGE ? periodError(range, today) : null;

  function choosePreset(key) {
    setOption(key);
    onChange(presetPeriod(key, today));
  }

  // Any day chooses its whole week. An empty or future date is ignored.
  function chooseWeek(day) {
    setOption(CALENDAR_WEEK);
    if (day && day <= today) {
      const week = weekOf(day);
      setWeekDay(day);
      onChange({ from: week[0], to: week[6] });
    }
  }

  // Starts with the period on screen (without the days to come of the current week)
  function openRange() {
    setOption(RANGE);
    changeRange({ from: period.from, to: period.to > today ? today : period.to });
  }

  function changeRange(newRange) {
    setRange(newRange);
    if (!periodError(newRange, today)) {
      onChange(newRange);
    }
  }

  return (
    <div className="mb-4">
      <fieldset className="category-pills flex-wrap mb-2" aria-label="Periodo">
        {PRESETS.map(({ key, label }) => (
          <Pill key={key} active={option === key} onClick={() => choosePreset(key)}>{label}</Pill>
        ))}
        <Pill active={option === CALENDAR_WEEK} onClick={() => chooseWeek(weekDay)}>Elegir semana</Pill>
        <Pill active={option === RANGE} onClick={openRange}>Elegir fechas</Pill>
      </fieldset>
      {option === CALENDAR_WEEK && (
        <Form.Group controlId="sales-week" className="sales-date">
          <Form.Label className="small mb-1">Semana del día</Form.Label>
          <Form.Control type="date" max={today} value={weekDay} onChange={(event) => chooseWeek(event.target.value)} />
        </Form.Group>
      )}
      {option === RANGE && (
        <>
          <div className="d-flex flex-wrap gap-3">
            <Form.Group controlId="sales-from" className="sales-date">
              <Form.Label className="small mb-1">Desde</Form.Label>
              <Form.Control
                type="date"
                max={today}
                value={range.from}
                onChange={(event) => changeRange({ ...range, from: event.target.value })}
              />
            </Form.Group>
            <Form.Group controlId="sales-to" className="sales-date">
              <Form.Label className="small mb-1">Hasta</Form.Label>
              <Form.Control
                type="date"
                max={today}
                value={range.to}
                onChange={(event) => changeRange({ ...range, to: event.target.value })}
              />
            </Form.Group>
          </div>
          {error && <p className="text-danger small mt-2 mb-0" role="alert">{error}</p>}
        </>
      )}
    </div>
  );
}

function Pill({ active, onClick, children }) {
  return (
    <button type="button" className="category-pill" aria-pressed={active} onClick={onClick}>
      {children}
    </button>
  );
}
