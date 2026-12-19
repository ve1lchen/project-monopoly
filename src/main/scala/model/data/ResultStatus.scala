package model.data

/** Represents the outcome of a property purchase attempt.
  *
  * Allows callers to distinguish successful purchases from specific rule
  * violations without relying on exceptions.
  */
enum ResultStatus:
  case Success
  case NotPurchasable
  case OwnerIsYou
  case AlreadyOwned
  case InsufficientFunds
  case PlayerBankrupt
  case GameOver
