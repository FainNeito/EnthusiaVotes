# Contributor instructions

## Fork-to-parent synchronization

After each pull request merges into `FainNeito/EnthusiaVotes:main`, verify the merged head and reconcile that merge against `BadgersMC/EnthusiaVotes:main`. Preserve all parent fixes and canonical configuration. Update the relevant open upstream pull request or open a follow-up pull request so every merged fork change is submitted to the parent repository. Record the tested source revisions and checks, and address upstream review and CI findings within scope. Production deployment and server/plugin restarts require separate authorization.

## Change traceability

For behavior changes, keep requirements, implementation, verification evidence, limitations, and deployment state traceable in the project documentation and pull request. Do not report unrun checks as passing.
