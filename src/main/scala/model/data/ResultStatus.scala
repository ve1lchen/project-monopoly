package model.data

enum ResultStatus:
  case Success
  case NotPurchasable
  case OwnerIsYou
  case AlreadyOwned
  case InsufficientFunds
  case PlayerBankrupt
  case GameOver
