import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { addDays } from '../../shared/dates'
import { ANA, challenge, DAN, ELENA, participant, renderAsAna, TODAY } from '../../test/socialBackend'

describe('a new challenge', () => {
  it('creates the challenge with the friend picked on Social, invites them and opens it', async () => {
    const created = challenge({ id: 'ch-new', status: 'DRAFT', startDate: addDays(TODAY, 1), endDate: addDays(TODAY, 14),
      workouts: 10, days: 14, participants: [participant(ANA, 'ana@example.com')] })
    const invitedDan = { ...created, status: 'INVITING' as const,
      participants: [...created.participants, participant(DAN, 'dan@example.com', { status: 'INVITED' as const })] }
    const { requests, router } = renderAsAna(`/challenges/new?friend=${DAN}`, [], {
      'POST /api/v1/challenges': () => ({ status: 201, body: created }),
      'POST /api/v1/challenges/ch-new/invitations': () => ({ status: 200, body: invitedDan }),
    })
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'New challenge' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation', { name: 'Main' })).not.toBeInTheDocument()
    expect(await screen.findByRole('button', { name: 'dan' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByRole('button', { name: 'elena' })).toHaveAttribute('aria-pressed', 'false')

    await user.click(screen.getByRole('button', { name: '14 days' }))
    await user.click(screen.getByRole('button', { name: 'Lower goal' }))
    await user.click(screen.getByRole('button', { name: 'Lower goal' }))
    expect(screen.getByText('10 workouts in 14 days')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Create & send invites' }))

    // The page draws twice (the new challenge, then the list's refresh): wait until the heading stays.
    await waitFor(() => expect(screen.getByRole('heading', { name: '10 workouts in 14 days' })).toBeInTheDocument())
    expect(router.state.location.pathname).toBe('/challenges/ch-new')
    expect(requests.find((request) => request.url === '/api/v1/challenges' && request.method === 'POST')?.body)
      .toEqual({ workouts: 10, days: 14, startDate: addDays(TODAY, 1) })
    expect(requests.find((request) => request.url.endsWith('/invitations'))?.body).toEqual({ friendId: DAN })
  })

  it('shows the backend’s reason when the challenge is refused', async () => {
    renderAsAna('/challenges/new', [], {
      'POST /api/v1/challenges': () => ({ status: 400, body: { detail: 'A challenge cannot start in the past',
        code: 'social.challenge.start-in-past' } }),
    })

    await userEvent.click(await screen.findByRole('button', { name: 'Create challenge' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('A challenge cannot start in the past')
  })
})

describe('a challenge', () => {
  it('shows an active challenge: its stage, the client’s progress and the leaderboard', async () => {
    const { router } = renderAsAna('/challenges/ch1', [challenge()], {
      'POST /api/v1/workouts': () => ({ status: 201, body: { id: 'w1', startedAt: '', completedAt: null,
        exercises: [], canUndo: false, canRedo: false } }),
    })

    expect(await screen.findByRole('heading', { name: '12 workouts in 30 days' })).toBeInTheDocument()
    const stages = screen.getByRole('list', { name: 'Challenge stages' })
    expect(within(stages).getByText('Active').closest('li')).toHaveAttribute('aria-current', 'step')

    const mine = screen.getByRole('region', { name: 'Your progress' })
    expect(mine).toHaveTextContent('You’re 58% there')
    expect(mine).toHaveTextContent('7 / 12')
    expect(mine).toHaveTextContent('18 days left')

    const board = screen.getAllByRole('listitem').filter((item) => item.closest('ol')?.getAttribute('aria-label')
      === 'Leaderboard')
    expect(board.map((row) => row.textContent)).toEqual([expect.stringMatching(/^1.*dan.*8 \/ 12/),
      expect.stringMatching(/^2.*You.*7 \/ 12/)])
    expect(screen.queryByRole('button', { name: 'Cancel challenge' })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Start a workout' }))
    await waitFor(() => expect(router.state.location.pathname).toBe('/workouts/w1'))
  })

  it('lets an invited client join while invitations are open', async () => {
    const inviting = challenge({ status: 'INVITING', creatorId: DAN, startDate: addDays(TODAY, 2),
      endDate: addDays(TODAY, 31), participants: [participant(DAN, 'dan@example.com'),
        participant(ANA, 'ana@example.com', { status: 'INVITED' })] })
    const { requests } = renderAsAna('/challenges/ch1', [inviting], {
      'POST /api/v1/challenges/ch1/join': () => ({ status: 200, body: { ...inviting,
        participants: [participant(DAN, 'dan@example.com'), participant(ANA, 'ana@example.com')] } }),
    })

    expect(await screen.findByText('Invited')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Join challenge' }))

    expect(await screen.findByRole('region', { name: 'Your progress' })).toHaveTextContent('Starts in 2 days')
    expect(screen.queryByRole('button', { name: 'Join challenge' })).not.toBeInTheDocument()
    expect(requests.some((request) => request.url === '/api/v1/challenges/ch1/join')).toBe(true)
  })

  it('lets the creator invite another friend and cancel before it starts', async () => {
    const draft = challenge({ status: 'INVITING', startDate: addDays(TODAY, 1), endDate: addDays(TODAY, 30),
      participants: [participant(ANA, 'ana@example.com'), participant(DAN, 'dan@example.com', { status: 'INVITED' })] })
    const { requests } = renderAsAna('/challenges/ch1', [draft], {
      'POST /api/v1/challenges/ch1/invitations': () => ({ status: 200, body: { ...draft, participants: [
        ...draft.participants, participant(ELENA, 'elena@example.com', { status: 'INVITED' })] } }),
      'POST /api/v1/challenges/ch1/cancel': () => ({ status: 200, body: { ...draft, status: 'CANCELLED' } }),
    })
    const user = userEvent.setup()

    const invite = await screen.findByRole('region', { name: 'Invite friends' })
    expect(within(invite).queryByText('dan')).not.toBeInTheDocument()                     // already invited
    await user.click(within(invite).getByRole('button', { name: 'Invite' }))
    expect(requests.find((request) => request.url.endsWith('/invitations'))?.body).toEqual({ friendId: ELENA })
    expect(await screen.findByText('elena')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Cancel challenge' }))
    expect(await screen.findByText('CANCELLED')).toBeInTheDocument()
    expect(within(screen.getByRole('list', { name: 'Challenge stages' })).getByText('Cancelled')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancel challenge' })).not.toBeInTheDocument()
  })
})
